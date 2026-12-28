package com.dtf.bot.printerra.notifications.dto;

import com.dtf.bot.printerra.notifications.enums.DeliveryStatus;
import com.dtf.bot.printerra.notifications.enums.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID eventId, Integer orderId, NotificationType type,
        Long recipientTelegramId, DeliveryStatus status, int attempts,
        Instant createdAt, Instant nextAttemptAt, Instant sentAt,
        Integer telegramMessageId, String errorCode
) {}
