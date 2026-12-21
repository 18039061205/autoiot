package com.autoiot.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistentQueueTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldDropOldestWhenCapacityReachedAndDeleteAfterAck() throws Exception {
        try (PersistentQueue queue = new PersistentQueue(tempDir.resolve("queue.db"), 3)) {
            for (int i = 1; i <= 4; i++) {
                queue.enqueue("m" + i, "topic", "{}", "2026-12-21 10:0" + i + ":00.000");
            }

            assertEquals(3, queue.count());
            var first = queue.nextSendable(System.currentTimeMillis(), 60_000L);
            assertEquals("m2", first.messageId());
            queue.markSent("m2", System.currentTimeMillis());
            assertTrue(queue.acknowledge("m2"));
            assertFalse(queue.acknowledge("m2"));
            assertEquals(2, queue.count());
            var next = queue.nextSendable(System.currentTimeMillis(), 60_000L);
            assertEquals("m3", next.messageId());
            assertEquals(0L, next.lastSentAt());
        }
    }
}
