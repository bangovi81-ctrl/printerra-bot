package com.dtf.bot.printerra.orders.model;
import com.dtf.bot.printerra.orders.enums.UserRole;
import java.util.UUID;
public record Actor(UUID userId, Long telegramId, UserRole role) {}
