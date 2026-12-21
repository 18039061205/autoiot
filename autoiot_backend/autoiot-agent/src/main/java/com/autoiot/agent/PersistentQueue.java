package com.autoiot.agent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PersistentQueue implements AutoCloseable {

    private static final long RETENTION_MILLIS = 48L * 60 * 60 * 1000;

    private final Connection connection;
    private final int maxRecords;

    public PersistentQueue(Path path, int maxRecords) throws Exception {
        Files.createDirectories(path.toAbsolutePath().getParent());
        this.maxRecords = maxRecords;
        connection = DriverManager.getConnection("jdbc:sqlite:" + path.toAbsolutePath());
        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode=WAL");
            statement.execute("PRAGMA synchronous=FULL");
            statement.execute("PRAGMA busy_timeout=5000");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS agent_queue (
                        message_id TEXT PRIMARY KEY,
                        topic TEXT NOT NULL,
                        payload TEXT NOT NULL,
                        collect_time TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        last_sent_at INTEGER NOT NULL DEFAULT 0,
                        retry_count INTEGER NOT NULL DEFAULT 0
                    )
                    """);
            statement.execute("CREATE INDEX IF NOT EXISTS idx_agent_queue_created ON agent_queue(created_at)");
        }
    }

    public synchronized int enqueue(String messageId, String topic, String payload, String collectTime)
            throws SQLException {
        long now = System.currentTimeMillis();
        purgeExpired(now);
        int count = count();
        while (count >= maxRecords) {
            dropOldest();
            count--;
        }
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO agent_queue(message_id, topic, payload, collect_time, created_at, last_sent_at, retry_count)
                VALUES (?, ?, ?, ?, ?, 0, 0)
                """)) {
            insert.setString(1, messageId);
            insert.setString(2, topic);
            insert.setString(3, payload);
            insert.setString(4, collectTime);
            insert.setLong(5, now);
            insert.executeUpdate();
        }
        return count() + 1;
    }

    public synchronized int count() throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT COUNT(*) FROM agent_queue");
             ResultSet result = query.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    public synchronized QueueMessage nextSendable(long now, long retryMillis) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT message_id, topic, payload, collect_time, last_sent_at
                FROM agent_queue
                WHERE last_sent_at = 0 OR last_sent_at <= ?
                ORDER BY created_at ASC, rowid ASC
                LIMIT 1
                """)) {
            query.setLong(1, now - retryMillis);
            try (ResultSet result = query.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new QueueMessage(
                        result.getString(1),
                        result.getString(2),
                        result.getString(3),
                        result.getString(4),
                        result.getLong(5)
                );
            }
        }
    }

    public synchronized void markSent(String messageId, long now) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement("""
                UPDATE agent_queue
                SET last_sent_at = ?, retry_count = retry_count + 1
                WHERE message_id = ?
                """)) {
            update.setLong(1, now);
            update.setString(2, messageId);
            update.executeUpdate();
        }
    }

    public synchronized void resetSentState() throws SQLException {
        try (PreparedStatement update = connection.prepareStatement("UPDATE agent_queue SET last_sent_at = 0")) {
            update.executeUpdate();
        }
    }

    public synchronized boolean acknowledge(String messageId) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM agent_queue WHERE message_id = ?")) {
            delete.setString(1, messageId);
            return delete.executeUpdate() > 0;
        }
    }

    public synchronized int purgeExpired(long now) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM agent_queue WHERE created_at < ?")) {
            delete.setLong(1, now - RETENTION_MILLIS);
            return delete.executeUpdate();
        }
    }

    private void dropOldest() throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("""
                DELETE FROM agent_queue
                WHERE message_id IN (
                    SELECT message_id FROM agent_queue ORDER BY created_at ASC, rowid ASC LIMIT 1
                )
                """)) {
            delete.executeUpdate();
        }
    }

    @Override
    public synchronized void close() throws SQLException {
        connection.close();
    }

    public record QueueMessage(String messageId, String topic, String payload, String collectTime, long lastSentAt) {
    }
}
