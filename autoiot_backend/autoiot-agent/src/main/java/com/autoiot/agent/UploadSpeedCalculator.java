package com.autoiot.agent;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class UploadSpeedCalculator {

    private UploadSpeedCalculator() {
    }

    public static BigDecimal calculate(
            LinuxNetworkMonitor.Snapshot previous,
            LinuxNetworkMonitor.Snapshot current
    ) {
        if (previous == null || !previous.valid() || !current.valid()
                || !previous.interfaceName().equals(current.interfaceName())
                || current.txBytes() < previous.txBytes()) {
            return zero();
        }
        long elapsedMillis = current.timestampMillis() - previous.timestampMillis();
        if (elapsedMillis <= 0) {
            return zero();
        }
        long deltaBytes = current.txBytes() - previous.txBytes();
        return BigDecimal.valueOf(deltaBytes)
                .multiply(BigDecimal.valueOf(8))
                .divide(BigDecimal.valueOf(elapsedMillis * 1_000L), 3, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);
    }
}
