package com.autoiot.agent;

final class AdaptiveSendIntervalPolicy {

    private AdaptiveSendIntervalPolicy() {
    }

    static long intervalMillis(int backlog) {
        if (backlog > 100) {
            return 60_000L;
        }
        if (backlog > 20) {
            return 120_000L;
        }
        return 180_000L;
    }
}
