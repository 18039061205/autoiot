package com.autoiot.agent;

interface NetworkMonitor {
    LinuxNetworkMonitor.Snapshot snapshot();
    String mac();
    String privateIp();
}
