package com.dtf.bot.printerra.notifications.model;

import com.dtf.bot.printerra.notifications.enums.NotificationType;
import java.util.UUID;

public record NotificationEvent(UUID eventId, Integer orderId,
                                NotificationType type, Long recipientTelegramId) {}
