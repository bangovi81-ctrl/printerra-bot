package com.dtf.bot.printerra.orders.model;
import com.dtf.bot.printerra.orders.enums.UserRole;
import java.util.UUID;
/** Matches Registration's response exactly. */
public record RegisteredUser(UUID userId, Long telegramId, String firstName, String lastName,
                             String username, UserRole role, boolean active) {}
