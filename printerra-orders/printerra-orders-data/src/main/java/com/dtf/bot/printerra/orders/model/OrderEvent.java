package com.dtf.bot.printerra.orders.model;
import com.dtf.bot.printerra.orders.enums.EventType;
import java.util.UUID;
/** JSON contract with Notifications. Do not add fields to this HTTP payload. */
public record OrderEvent(UUID eventId, int orderId, EventType type, long recipientTelegramId) {}
