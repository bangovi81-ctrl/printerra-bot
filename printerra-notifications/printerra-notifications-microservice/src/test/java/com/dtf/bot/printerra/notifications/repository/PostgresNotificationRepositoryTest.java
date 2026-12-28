package com.dtf.bot.printerra.notifications.repository;

import com.dtf.bot.printerra.notifications.enums.*;
import com.dtf.bot.printerra.notifications.model.NotificationEvent;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in test: creates and drops only a randomly named, isolated schema. */
@EnabledIfEnvironmentVariable(named = "NOTIFICATIONS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class PostgresNotificationRepositoryTest {
    @Test
    void migrationIdempotencyLeaseRecoveryAndStaleClaim() {
        String schema = "notifications_test_" + UUID.randomUUID().toString().replace("-", "");
        var dataSource = new DriverManagerDataSource(
                System.getenv("NOTIFICATIONS_TEST_DB_URL"),
                System.getenv("NOTIFICATIONS_TEST_DB_USER"),
                System.getenv("NOTIFICATIONS_TEST_DB_PASSWORD"));
        var props = new Properties();
        props.setProperty("currentSchema", schema);
        dataSource.setConnectionProperties(props);
        var jdbc = new JdbcTemplate(dataSource);

        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                    .locations("classpath:db/migration").load().migrate();
            var repository = new JdbcNotificationRepositoryAdapter(new NamedParameterJdbcTemplate(dataSource));
            Instant now = Instant.parse("2026-12-28T10:00:00Z");
            UUID id = UUID.randomUUID();
            var event = new NotificationEvent(id, 12345, NotificationType.ORDER_CREATED, 101L);
            assertEquals(DeliveryStatus.PENDING, repository.enqueue(event, now).status());
            assertEquals(event, repository.enqueue(event, now.plusSeconds(1)).event());
            var first = repository.claimNext(now, now.plusSeconds(120), 3).orElseThrow();
            assertTrue(repository.claimNext(now.plusSeconds(1), now.plusSeconds(121), 3).isEmpty());
            var second = repository.claimNext(now.plusSeconds(120), now.plusSeconds(240), 3).orElseThrow();
            assertEquals(2, second.attempts());
            assertFalse(repository.markSent(first, 88, now.plusSeconds(121)));
            assertTrue(repository.markSent(second, 99, now.plusSeconds(122)));
            var result = repository.findById(id).orElseThrow();
            assertEquals(DeliveryStatus.SENT, result.status());
            assertEquals(99, result.telegramMessageId());
            assertTrue(repository.claimNext(now.plusSeconds(300), now.plusSeconds(420), 3).isEmpty());
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }
}
