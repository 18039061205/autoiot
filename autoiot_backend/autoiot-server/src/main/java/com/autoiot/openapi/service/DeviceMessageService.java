package com.autoiot.openapi.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.autoiot.cache.DeviceCacheSnapshot;
import com.autoiot.cache.DeviceCacheStore;
import com.autoiot.common.TimeSupport;
import com.autoiot.openapi.domain.AckMessage;
import com.autoiot.openapi.domain.BandwidthMessage;
import com.autoiot.openapi.domain.DeviceRegisterMessage;
import com.autoiot.openapi.domain.DeviceStatusMessage;
import com.autoiot.openapi.entity.AuDeviceBandwidth;
import com.autoiot.openapi.mapper.AuDeviceBandwidthMapper;
import com.autoiot.openapi.mapper.AuDeviceMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeviceMessageService {

    private static final Logger log = LoggerFactory.getLogger(DeviceMessageService.class);
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String MAC_PATTERN = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$";

    private final ObjectMapper objectMapper;
    private final DeviceLookupService lookupService;
    private final WarningService warningService;
    private final DeadLetterService deadLetterService;
    private final AuDeviceMapper deviceMapper;
    private final AuDeviceBandwidthMapper bandwidthMapper;
    private final DeviceCacheStore cacheStore;
    private final RedissonClient redissonClient;

    public Optional<AckMessage> handleRegister(String topicSn, String payload) {
        DeviceRegisterMessage message;
        try {
            message = objectMapper.readValue(payload, DeviceRegisterMessage.class);
        } catch (JsonProcessingException e) {
            invalidJson(topicSn, "register", payload, e);
            return Optional.empty();
        }
        if (!validCommon(message.getSchemaVersion(), message.getMessageId(), message.getSn())
                || !message.getSn().equals(topicSn)) {
            invalid(topicSn, "register", message.getMessageId(), payload, "INVALID_REGISTER", "注册消息字段或SN不一致");
            return Optional.empty();
        }
        String mac = normalizeMac(message.getMac());
        if (mac == null) {
            invalid(topicSn, "register", message.getMessageId(), payload, "INVALID_MAC", "MAC地址格式不正确");
            return Optional.empty();
        }

        DeviceCacheSnapshot device = lookupService.resolve(message.getSn());
        if (device == null) {
            warningService.record(WarningService.TYPE_UNKNOWN_DEVICE, null, message.getSn(), mac);
            return Optional.empty();
        }
        if (!device.getDeviceMac().equals(mac)) {
            warningService.record(WarningService.TYPE_SN_MAC_MISMATCH, device.getId(), message.getSn(), mac);
        }

        LocalDateTime now = TimeSupport.now();
        deviceMapper.markOnline(device.getId(), blankToNull(message.getPrivateIp()), now);
        device.setOnlineStatus(1);
        device.setPrivateIp(blankToNull(message.getPrivateIp()));
        device.setLastOnlineTime(now);
        cacheStore.cacheDevice(device);
        return Optional.of(ack(message.getMessageId()));
    }

    public Optional<AckMessage> handleBandwidth(String topicSn, String payload) {
        BandwidthMessage message;
        try {
            message = objectMapper.readValue(payload, BandwidthMessage.class);
        } catch (JsonProcessingException e) {
            invalidJson(topicSn, "bandwidth", payload, e);
            return Optional.empty();
        }
        if (!validCommon(message.getSchemaVersion(), message.getMessageId(), message.getSn())
                || !message.getSn().equals(topicSn)) {
            invalid(topicSn, "bandwidth", message.getMessageId(), payload, "INVALID_BANDWIDTH", "带宽消息字段或SN不一致");
            return Optional.empty();
        }
        String mac = normalizeMac(message.getMac());
        LocalDateTime collectTime;
        LocalDateTime receiveTime;
        try {
            collectTime = LocalDateTime.parse(message.getCollectTime(), TIME_FORMATTER);
            receiveTime = LocalDateTime.parse(message.getReceiveTime(), TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            invalid(topicSn, "bandwidth", message.getMessageId(), payload, "INVALID_TIME", "时间格式不正确");
            return Optional.empty();
        }
        if (mac == null || !alignedToFiveMinutes(collectTime) || receiveTime.isBefore(collectTime)
                || message.getUploadSpeed() == null || message.getUploadSpeed().signum() < 0
                || message.getUploadSpeed().compareTo(new BigDecimal("1000000")) > 0) {
            invalid(topicSn, "bandwidth", message.getMessageId(), payload, "INVALID_BANDWIDTH", "采样字段不在允许范围");
            return Optional.empty();
        }
        String expectedMessageId = message.getSn() + ":" + collectTime.atZone(ZONE).toInstant().toEpochMilli();
        if (!expectedMessageId.equals(message.getMessageId())) {
            invalid(topicSn, "bandwidth", message.getMessageId(), payload, "INVALID_MESSAGE_ID", "messageId与SN或采样时间不一致");
            return Optional.empty();
        }

        DeviceCacheSnapshot device = lookupService.resolve(message.getSn());
        if (device == null) {
            warningService.record(WarningService.TYPE_UNKNOWN_DEVICE, null, message.getSn(), mac);
            return Optional.empty();
        }
        if (!device.getDeviceMac().equals(mac)) {
            warningService.record(WarningService.TYPE_SN_MAC_MISMATCH, device.getId(), message.getSn(), mac);
        }

        RLock lock = redissonClient.getLock("autoiot:bandwidth:lock:" + message.getMessageId());
        boolean locked = false;
        try {
            locked = lock.tryLock(2, 30, TimeUnit.SECONDS);
            if (!locked) {
                return Optional.empty();
            }
            if (bandwidthMapper.countByDeviceAndCollectTime(device.getId(), collectTime) == 0) {
                AuDeviceBandwidth bandwidth = new AuDeviceBandwidth();
                bandwidth.setDeviceId(device.getId());
                bandwidth.setSn(message.getSn());
                bandwidth.setMac(mac);
                bandwidth.setUploadSpeed(message.getUploadSpeed().setScale(3, java.math.RoundingMode.HALF_UP));
                bandwidth.setCollectTime(collectTime);
                bandwidth.setReceiveTime(receiveTime);
                bandwidth.setUploadTime(TimeSupport.now());
                try {
                    bandwidthMapper.insert(bandwidth);
                } catch (DuplicateKeyException ignored) {
                    // 唯一索引是分布式锁之外的第二层幂等保护。
                }
            }
            LocalDateTime now = TimeSupport.now();
            deviceMapper.touchOnline(device.getId(), now);
            device.setOnlineStatus(1);
            device.setLastOnlineTime(now);
            cacheStore.cacheDevice(device);
            return Optional.of(ack(message.getMessageId()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    public void handleStatus(String topicSn, String payload) {
        try {
            DeviceStatusMessage message = objectMapper.readValue(payload, DeviceStatusMessage.class);
            if (!topicSn.equals(message.getSn())) {
                invalid(topicSn, "status", null, payload, "INVALID_STATUS", "状态消息SN不一致");
                return;
            }
            DeviceCacheSnapshot device = lookupService.resolve(message.getSn());
            if (device == null) {
                warningService.record(WarningService.TYPE_UNKNOWN_DEVICE, null, topicSn, "");
                return;
            }
            if ("OFFLINE".equalsIgnoreCase(message.getStatus())) {
                deviceMapper.markOffline(device.getId(), TimeSupport.now());
                device.setOnlineStatus(0);
                cacheStore.cacheDevice(device);
            } else if ("ONLINE".equalsIgnoreCase(message.getStatus())) {
                LocalDateTime now = TimeSupport.now();
                deviceMapper.touchOnline(device.getId(), now);
                String reported = message.getAgentVersion();
                if (reported != null && reported.length() <= 32
                        && reported.matches("(0|[1-9][0-9]*)[.](0|[1-9][0-9]*)[.](0|[1-9][0-9]*)")) {
                    deviceMapper.updateAgentVersion(device.getId(), reported);
                    device.setAgentVersion(reported);
                }
                device.setOnlineStatus(1);
                device.setLastOnlineTime(now);
                cacheStore.cacheDevice(device);
            }
        } catch (JsonProcessingException e) {
            invalidJson(topicSn, "status", payload, e);
        }
    }

    private boolean validCommon(Integer schemaVersion, String messageId, String sn) {
        return schemaVersion != null && schemaVersion == 1
                && messageId != null && !messageId.isBlank() && messageId.length() <= 128
                && sn != null && !sn.isBlank() && sn.length() <= 16;
    }

    private boolean alignedToFiveMinutes(LocalDateTime time) {
        return time.getSecond() == 0 && time.getNano() == 0 && time.getMinute() % 5 == 0;
    }

    private String normalizeMac(String mac) {
        if (mac == null || !mac.matches(MAC_PATTERN)) {
            return null;
        }
        return mac.trim().replace('-', ':').toUpperCase();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AckMessage ack(String messageId) {
        AckMessage ack = new AckMessage();
        ack.setMessageId(messageId);
        ack.setSuccess(true);
        ack.setCode("OK");
        ack.setMessage("success");
        ack.setServerTime(TimeSupport.now());
        return ack;
    }

    private void invalidJson(String sn, String type, String payload, Exception e) {
        log.warn("MQTT {} 消息不是合法JSON: {}", type, e.getMessage());
        safeDeadLetter(sn, type, null, payload, "INVALID_JSON", e.getMessage());
    }

    private void invalid(String sn, String type, String messageId, String payload, String errorType, String message) {
        log.warn("MQTT {} 消息校验失败: {}", type, message);
        safeDeadLetter(sn, type, messageId, payload, errorType, message);
    }

    private void safeDeadLetter(
            String sn,
            String type,
            String messageId,
            String payload,
            String errorType,
            String message
    ) {
        try {
            deadLetterService.record("autoiot/v1/devices/" + sn + "/" + type, messageId, payload, errorType, message);
        } catch (RuntimeException e) {
            log.error("写MQTT死信表失败", e);
        }
    }
}
