package com.autoiot.agent;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.List;

public class LinuxNetworkMonitor implements NetworkMonitor {

    private final String configuredInterface;
    private volatile String interfaceName;
    private volatile String mac;
    private volatile String privateIp;

    public LinuxNetworkMonitor(String configuredInterface) throws IOException {
        this.configuredInterface = configuredInterface;
        refreshIdentity();
    }

    public Snapshot snapshot() {
        String name = interfaceName;
        try {
            if ("auto".equalsIgnoreCase(configuredInterface)) {
                String current = detectDefaultInterface();
                if (!current.equals(interfaceName)) {
                    refreshIdentity();
                    name = interfaceName;
                }
            }
            long txBytes = readTxBytes(name);
            return new Snapshot(name, mac, privateIp, txBytes, System.currentTimeMillis(), true);
        } catch (Exception e) {
            return new Snapshot(name, mac, privateIp, -1L, System.currentTimeMillis(), false);
        }
    }

    public String mac() {
        return mac;
    }

    public String privateIp() {
        return privateIp;
    }

    private void refreshIdentity() throws IOException {
        String name = "auto".equalsIgnoreCase(configuredInterface)
                ? detectDefaultInterface()
                : configuredInterface;
        interfaceName = name;
        mac = Files.readString(Path.of("/sys/class/net", name, "address"), StandardCharsets.UTF_8)
                .trim().replace('-', ':').toUpperCase();
        privateIp = findIpv4(name);
    }

    private String detectDefaultInterface() throws IOException {
        List<String> lines = Files.readAllLines(Path.of("/proc/net/route"), StandardCharsets.UTF_8);
        for (String line : lines.subList(1, lines.size())) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length > 2 && "00000000".equals(parts[1])) {
                return parts[0];
            }
        }
        throw new IOException("无法从 /proc/net/route 检测默认出口网卡");
    }

    private long readTxBytes(String name) throws IOException {
        List<String> lines = Files.readAllLines(Path.of("/proc/net/dev"), StandardCharsets.UTF_8);
        for (String line : lines) {
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String iface = line.substring(0, colon).trim();
            if (!name.equals(iface)) {
                continue;
            }
            String[] fields = line.substring(colon + 1).trim().split("\\s+");
            if (fields.length < 9) {
                throw new IOException("网卡计数器格式不正确: " + name);
            }
            return Long.parseLong(fields[8]);
        }
        throw new IOException("未找到网卡计数器: " + name);
    }

    private String findIpv4(String name) throws IOException {
        NetworkInterface networkInterface = NetworkInterface.getByName(name);
        if (networkInterface == null) {
            return "";
        }
        Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
        while (addresses.hasMoreElements()) {
            java.net.InetAddress address = addresses.nextElement();
            if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                return address.getHostAddress();
            }
        }
        return "";
    }

    public record Snapshot(
            String interfaceName,
            String mac,
            String privateIp,
            long txBytes,
            long timestampMillis,
            boolean valid
    ) {
    }
}
