package com.autoiot.agent;

import java.util.concurrent.ThreadLocalRandom;

final class MockNetworkMonitor implements NetworkMonitor {
    private final String mac;
    private long previousMillis = System.currentTimeMillis();
    private long bytes;

    MockNetworkMonitor(String mac) {
        this.mac = mac;
    }

    @Override
    public String mac() {
        return mac;
    }

    @Override
    public String privateIp() {
        return "127.0.0.1";
    }

    @Override
    public LinuxNetworkMonitor.Snapshot snapshot() {
        return sample(System.currentTimeMillis());
    }

    LinuxNetworkMonitor.Snapshot sample(long now) {
        // 1 Mbps = 125 字节/毫秒，复用真实采集的差分测速逻辑。
        int mbps = ThreadLocalRandom.current().nextInt(1, 101);
        bytes += Math.max(0, now - previousMillis) * 125L * mbps;
        previousMillis = now;
        return new LinuxNetworkMonitor.Snapshot("mock", mac, privateIp(), bytes, now, true);
    }
}
