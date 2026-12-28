package com.dtf.bot.printerra.notifications.model;

import com.dtf.bot.printerra.notifications.enums.DeliveryStatus;
import java.time.Instant;

public record NotificationRecord(
        NotificationEvent event,
        DeliveryStatus status,
        int attempts,
        Instant createdAt,
        Instant nextAttemptAt,
        Instant sentAt,
        Integer telegramMessageId,
        String errorCode
) {}
