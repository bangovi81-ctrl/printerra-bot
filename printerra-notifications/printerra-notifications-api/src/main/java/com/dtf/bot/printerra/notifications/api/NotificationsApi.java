package com.dtf.bot.printerra.notifications.api;

import com.dtf.bot.printerra.notifications.dto.NotificationResponse;
import com.dtf.bot.printerra.notifications.dto.OrderEventRequest;
import java.util.UUID;

public interface NotificationsApi {
    NotificationResponse enqueue(OrderEventRequest request);
    NotificationResponse get(UUID eventId);
}
