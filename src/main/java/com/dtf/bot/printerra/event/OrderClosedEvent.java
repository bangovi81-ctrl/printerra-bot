package com.dtf.bot.printerra.event;

/** Событие фактического перехода заказа в CLOSED. */
public record OrderClosedEvent(
        Integer orderId,
        Long creatorTelegramId,
        String pickupPoint
) {}
