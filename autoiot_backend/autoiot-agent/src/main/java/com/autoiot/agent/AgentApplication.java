package com.autoiot.agent;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

public final class AgentApplication {

    private AgentApplication() {
    }

    public static void main(String[] args) throws Exception {
        Path configPath = Path.of(
                System.getenv().getOrDefault("AUTOIT_AGENT_CONFIG", "/etc/autoiot/agent.properties")
        );
        for (int i = 0; i < args.length - 1; i++) {
            if ("--config".equals(args[i])) {
                configPath = Path.of(args[i + 1]);
            }
        }
        AgentConfig config = AgentConfig.load(configPath);
        AgentRuntime runtime = new AgentRuntime(config);
        CountDownLatch shutdown = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            runtime.close();
            shutdown.countDown();
        }, "agent-shutdown"));
        runtime.start();
        shutdown.await();
    }
}
