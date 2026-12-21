package com.autoiot.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class TimeSupport {

    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private TimeSupport() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }
}
