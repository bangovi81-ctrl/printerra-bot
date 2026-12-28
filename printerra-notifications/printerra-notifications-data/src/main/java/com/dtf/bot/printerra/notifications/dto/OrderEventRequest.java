package com.dtf.bot.printerra.notifications.dto;

import com.dtf.bot.printerra.notifications.enums.NotificationType;
import java.util.UUID;

/** Only Orders may submit events; recipient comes from persisted order/assignment. */
public record OrderEventRequest(
        UUID eventId,
        Integer orderId,
        NotificationType type,
        Long recipientTelegramId
) {}
