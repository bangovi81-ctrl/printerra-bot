package com.dtf.bot.printerra.orders.dto;
import java.util.UUID;
public record StartOrderRequest(UUID creationEventId, Long executorTelegramId) {}
