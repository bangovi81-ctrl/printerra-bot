package com.dtf.bot.printerra.notifications.service;

import com.dtf.bot.printerra.notifications.api.NotificationDeliveryApi;
import com.dtf.bot.printerra.notifications.exception.TelegramDeliveryException;
import com.dtf.bot.printerra.notifications.spi.NotificationRepositoryPort;
import com.dtf.bot.printerra.notifications.spi.TelegramNotificationPort;
import java.time.Clock;
import java.time.Duration;

public class NotificationDeliveryService implements NotificationDeliveryApi {
    private final NotificationRepositoryPort repository;
    private final TelegramNotificationPort telegram;
    private final NotificationMessageFactory messages;
    private final Clock clock;
    private final int maxAttempts;
    private final Duration leaseDuration;

    public NotificationDeliveryService(NotificationRepositoryPort repository, TelegramNotificationPort telegram,
                                       NotificationMessageFactory messages, Clock clock,
                                       int maxAttempts, Duration leaseDuration) {
        if (maxAttempts < 1 || maxAttempts > 20 || leaseDuration == null
                || leaseDuration.compareTo(Duration.ofSeconds(60)) < 0) {
            throw new IllegalArgumentException("Invalid delivery configuration");
        }
        this.repository = repository;
        this.telegram = telegram;
        this.messages = messages;
        this.clock = clock;
        this.maxAttempts = maxAttempts;
        this.leaseDuration = leaseDuration;
    }

    /** Processes at most one claimed event without holding a DB transaction during Telegram I/O. */
    @Override
    public boolean deliverNext() {
        var now = clock.instant();
        var candidate = repository.claimNext(now, now.plus(leaseDuration), maxAttempts);
        if (candidate.isEmpty()) return false;
        var claim = candidate.get();
        int messageId;
        try {
            messageId = telegram.send(messages.create(claim.event()));
            if (messageId <= 0) throw new TelegramDeliveryException("INVALID_TELEGRAM_REPLY", true, 0);
        } catch (TelegramDeliveryException ex) {
            if (!ex.retryable() || claim.attempts() >= maxAttempts) {
                repository.markFailed(claim, ex.code(), clock.instant());
            } else {
                long backoff = Math.min(300, 10L << Math.min(5, claim.attempts() - 1));
                long delay = Math.max(backoff, ex.retryAfterSeconds());
                repository.reschedule(claim, ex.code(), clock.instant().plusSeconds(delay));
            }
            return true;
        }
        // A lost DB acknowledgement must not cause an immediate re-send.
        // The lease will expire and a later attempt may repeat delivery.
        repository.markSent(claim, messageId, clock.instant());
        return true;
    }
}
