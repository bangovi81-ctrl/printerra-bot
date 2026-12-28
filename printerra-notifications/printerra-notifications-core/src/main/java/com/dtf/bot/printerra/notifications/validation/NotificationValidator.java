package com.dtf.bot.printerra.notifications.validation;

import com.dtf.bot.printerra.notifications.dto.OrderEventRequest;
import com.dtf.bot.printerra.notifications.exception.InvalidNotificationException;
import com.dtf.bot.printerra.notifications.model.NotificationEvent;

public class NotificationValidator {
    public NotificationEvent validate(OrderEventRequest request) {
        if (request == null || request.eventId() == null || request.type() == null
                || request.orderId() == null || request.orderId() < 10000 || request.orderId() > 99999
                || request.recipientTelegramId() == null || request.recipientTelegramId() <= 0) {
            throw new InvalidNotificationException("Обязательны eventId, type, пятизначный orderId и положительный recipientTelegramId");
        }
        return new NotificationEvent(request.eventId(), request.orderId(), request.type(), request.recipientTelegramId());
    }
}
