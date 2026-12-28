package com.dtf.bot.printerra.notifications.repository;

import com.dtf.bot.printerra.notifications.enums.DeliveryStatus;
import com.dtf.bot.printerra.notifications.enums.NotificationType;
import com.dtf.bot.printerra.notifications.model.*;
import com.dtf.bot.printerra.notifications.spi.NotificationRepositoryPort;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class JdbcNotificationRepositoryAdapter implements NotificationRepositoryPort {
    private final NamedParameterJdbcTemplate jdbc;

    public JdbcNotificationRepositoryAdapter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<NotificationRecord> ROW = (rs, n) -> new NotificationRecord(
            readEvent(rs), DeliveryStatus.valueOf(rs.getString("status")), rs.getInt("attempts"),
            instant(rs, "created_at"), instant(rs, "next_attempt_at"),
            instant(rs, "sent_at"), rs.getObject("telegram_message_id", Integer.class),
            rs.getString("error_code"));

    @Override
    public NotificationRecord enqueue(NotificationEvent event, Instant now) {
        jdbc.update("""
                INSERT INTO notification_events (event_id, order_id, event_type, recipient_telegram_id,
                    status, attempts, created_at, updated_at, next_attempt_at)
                VALUES (:id, :orderId, :type, :recipient, 'PENDING', 0, :now, :now, :now)
                ON CONFLICT (event_id) DO NOTHING
                """, Map.of("id", event.eventId(), "orderId", event.orderId(),
                "type", event.type().name(), "recipient", event.recipientTelegramId(), "now", timestamp(now)));
        // Separate read after INSERT: sees the original row even when a concurrent insert won.
        return findById(event.eventId()).orElseThrow(() -> new IllegalStateException("Notification row missing"));
    }

    @Override
    public Optional<NotificationRecord> findById(UUID eventId) {
        return jdbc.query("SELECT * FROM notification_events WHERE event_id = :id",
                Map.of("id", eventId), ROW).stream().findFirst();
    }

    @Override
    public Optional<DeliveryClaim> claimNext(Instant now, Instant leaseUntil, int maxAttempts) {
        // Recover a final crashed/expired attempt without leaving a row SENDING forever.
        jdbc.update("""
                UPDATE notification_events
                SET status = 'FAILED', error_code = 'ATTEMPTS_EXHAUSTED',
                    lease_token = NULL, lease_until = NULL, next_attempt_at = NULL, updated_at = :now
                WHERE attempts >= :maxAttempts AND
                    ((status = 'SENDING' AND lease_until <= :now) OR status = 'PENDING')
                """, Map.of("maxAttempts", maxAttempts, "now", timestamp(now)));

        UUID leaseToken = UUID.randomUUID();
        return jdbc.query("""
                WITH candidate AS (
                    SELECT event_id FROM notification_events
                    WHERE attempts < :maxAttempts AND
                        ((status = 'PENDING' AND next_attempt_at <= :now)
                        OR (status = 'SENDING' AND lease_until <= :now))
                    ORDER BY next_attempt_at, created_at, event_id
                    LIMIT 1 FOR UPDATE SKIP LOCKED
                )
                UPDATE notification_events n
                SET status = 'SENDING', attempts = n.attempts + 1,
                    lease_token = :leaseToken, lease_until = :leaseUntil, updated_at = :now
                FROM candidate
                WHERE n.event_id = candidate.event_id
                RETURNING n.*
                """, Map.of("maxAttempts", maxAttempts, "now", timestamp(now),
                        "leaseToken", leaseToken, "leaseUntil", timestamp(leaseUntil)),
                (rs, n) -> new DeliveryClaim(readEvent(rs), rs.getObject("lease_token", UUID.class),
                        rs.getInt("attempts"))).stream().findFirst();
    }

    @Override
    public boolean markSent(DeliveryClaim claim, int messageId, Instant now) {
        return jdbc.update("""
                UPDATE notification_events
                SET status = 'SENT', telegram_message_id = :messageId, sent_at = :now,
                    updated_at = :now, lease_token = NULL, lease_until = NULL,
                    next_attempt_at = NULL, error_code = NULL
                WHERE event_id = :id AND status = 'SENDING' AND lease_token = :lease
                """, Map.of("id", claim.event().eventId(), "lease", claim.leaseToken(),
                "messageId", messageId, "now", timestamp(now))) == 1;
    }

    @Override
    public boolean markFailed(DeliveryClaim claim, String code, Instant now) {
        return jdbc.update("""
                UPDATE notification_events
                SET status = 'FAILED', error_code = :code, updated_at = :now,
                    lease_token = NULL, lease_until = NULL, next_attempt_at = NULL
                WHERE event_id = :id AND status = 'SENDING' AND lease_token = :lease
                """, Map.of("id", claim.event().eventId(), "lease", claim.leaseToken(),
                "code", code, "now", timestamp(now))) == 1;
    }

    @Override
    public boolean reschedule(DeliveryClaim claim, String code, Instant nextAttemptAt) {
        return jdbc.update("""
                UPDATE notification_events
                SET status = 'PENDING', error_code = :code, updated_at = CURRENT_TIMESTAMP,
                    lease_token = NULL, lease_until = NULL, next_attempt_at = :next
                WHERE event_id = :id AND status = 'SENDING' AND lease_token = :lease
                """, Map.of("id", claim.event().eventId(), "lease", claim.leaseToken(),
                "code", code, "next", timestamp(nextAttemptAt))) == 1;
    }

    private static NotificationEvent readEvent(ResultSet rs) throws SQLException {
        return new NotificationEvent(rs.getObject("event_id", UUID.class), rs.getInt("order_id"),
                NotificationType.valueOf(rs.getString("event_type")), rs.getLong("recipient_telegram_id"));
    }

    private static Instant instant(ResultSet rs, String name) throws SQLException {
        OffsetDateTime value = rs.getObject(name, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime timestamp(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
