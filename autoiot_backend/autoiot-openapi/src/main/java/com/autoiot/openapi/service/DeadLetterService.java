package com.autoiot.openapi.service;

import org.springframework.stereotype.Service;

import com.autoiot.common.TimeSupport;
import com.autoiot.openapi.entity.AuMqttDeadLetter;
import com.autoiot.openapi.mapper.AuMqttDeadLetterMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final AuMqttDeadLetterMapper mapper;

    public void record(String topic, String messageId, String payload, String errorType, String errorMessage) {
        AuMqttDeadLetter item = new AuMqttDeadLetter();
        item.setTopic(topic);
        item.setMessageId(messageId);
        item.setPayload(payload == null ? "" : payload);
        item.setErrorType(errorType);
        item.setErrorMessage(errorMessage == null ? null : errorMessage.substring(0, Math.min(500, errorMessage.length())));
        item.setReceivedTime(TimeSupport.now());
        mapper.insert(item);
    }
}
