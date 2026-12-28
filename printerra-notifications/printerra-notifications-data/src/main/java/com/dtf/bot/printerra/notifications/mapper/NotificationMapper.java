package com.dtf.bot.printerra.notifications.mapper;

import com.dtf.bot.printerra.notifications.dto.NotificationResponse;
import com.dtf.bot.printerra.notifications.model.NotificationRecord;

public class NotificationMapper {
    public NotificationResponse toResponse(NotificationRecord record) {
        var e = record.event();
        return new NotificationResponse(e.eventId(), e.orderId(), e.type(), e.recipientTelegramId(),
                record.status(), record.attempts(), record.createdAt(), record.nextAttemptAt(),
                record.sentAt(), record.telegramMessageId(), record.errorCode());
    }
}
