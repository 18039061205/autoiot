package com.autoiot.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class UploadSpeedCalculatorTest {

    @Test
    void shouldCalculateMbpsFromByteDelta() {
        var previous = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                1_000_000L, 1_000L, true);
        var current = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                4_250_000L, 301_000L, true);

        assertEquals(new BigDecimal("0.087"), UploadSpeedCalculator.calculate(previous, current));
    }

    @Test
    void shouldReturnZeroWhenCounterDecreases() {
        var previous = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                5_000L, 1_000L, true);
        var current = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                1_000L, 301_000L, true);

        assertEquals(new BigDecimal("0.000"), UploadSpeedCalculator.calculate(previous, current));
    }

    @Test
    void shouldReturnZeroWhenReadFailed() {
        var previous = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                1_000L, 1_000L, true);
        var current = new LinuxNetworkMonitor.Snapshot("eth0", "AA:BB:CC:DD:EE:FF", "10.0.0.2",
                -1L, 301_000L, false);

        assertEquals(new BigDecimal("0.000"), UploadSpeedCalculator.calculate(previous, current));
    }
}
