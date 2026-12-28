package com.dtf.bot.printerra.notifications.spi;

import com.dtf.bot.printerra.notifications.model.OutgoingNotification;

public interface TelegramNotificationPort {
    /** Returns Telegram message_id on acknowledged delivery. */
    int send(OutgoingNotification message);
}
