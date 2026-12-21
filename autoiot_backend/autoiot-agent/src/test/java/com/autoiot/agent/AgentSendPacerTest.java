package com.autoiot.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AgentSendPacerTest {

    @Test
    void shouldUseConfirmedBacklogThresholds() {
        assertEquals(180_000L, AdaptiveSendIntervalPolicy.intervalMillis(1));
        assertEquals(180_000L, AdaptiveSendIntervalPolicy.intervalMillis(20));
        assertEquals(120_000L, AdaptiveSendIntervalPolicy.intervalMillis(21));
        assertEquals(120_000L, AdaptiveSendIntervalPolicy.intervalMillis(100));
        assertEquals(60_000L, AdaptiveSendIntervalPolicy.intervalMillis(101));
    }

    @Test
    void shouldKeepPacingBetweenScheduledCollections() {
        AgentSendPacer pacer = new AgentSendPacer();
        pacer.recordSend(1_000L, 101);

        assertFalse(pacer.canSend(60_999L));
        assertTrue(pacer.canSend(61_000L));
    }

    @Test
    void shouldAllowImmediateSendAfterExplicitReset() {
        AgentSendPacer pacer = new AgentSendPacer();
        pacer.recordSend(1_000L, 101);

        pacer.reset();

        assertTrue(pacer.canSend(1_001L));
    }
}
