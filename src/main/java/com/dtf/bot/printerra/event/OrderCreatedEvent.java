package com.dtf.bot.printerra.event;

import java.util.UUID;

/** Неизменяемый снимок данных, необходимых для уведомления исполнителю. */
public record OrderCreatedEvent(
        Integer orderId,
        UUID notificationKey,
        Long executorTelegramId,
        String pickupPoint,
        String description
) {}
