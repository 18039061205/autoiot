package com.autoiot.agent;

final class AgentSendPacer {

    private long nextSendAt = 0L;

    boolean canSend(long now) {
        return now >= nextSendAt;
    }

    void recordSend(long now, int backlog) {
        nextSendAt = now + AdaptiveSendIntervalPolicy.intervalMillis(backlog);
    }

    void reset() {
        nextSendAt = 0L;
    }
}
