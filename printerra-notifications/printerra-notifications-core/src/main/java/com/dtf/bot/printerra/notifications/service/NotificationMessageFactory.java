package com.dtf.bot.printerra.notifications.service;

import com.dtf.bot.printerra.notifications.model.NotificationEvent;
import com.dtf.bot.printerra.notifications.model.OutgoingNotification;

public class NotificationMessageFactory {
    public static final String START_PREFIX = "START:";

    public OutgoingNotification create(NotificationEvent event) {
        return switch (event.type()) {
            case ORDER_CREATED -> new OutgoingNotification(event.recipientTelegramId(),
                    "🆕 Новый заказ #" + event.orderId() + "\nСтатус: Открыто",
                    "В процессе", START_PREFIX + event.eventId());
            case ORDER_CLOSED -> new OutgoingNotification(event.recipientTelegramId(),
                    "✅ Заказ #" + event.orderId() + " готов!\nСтатус: Закрыто", null, null);
        };
    }
}
