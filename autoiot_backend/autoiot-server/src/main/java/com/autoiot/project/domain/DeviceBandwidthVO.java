package com.autoiot.project.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DeviceBandwidthVO(LocalDateTime collectTime, BigDecimal uploadSpeed) {}
