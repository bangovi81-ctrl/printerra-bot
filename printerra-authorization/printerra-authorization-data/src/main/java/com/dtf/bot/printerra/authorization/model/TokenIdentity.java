package com.dtf.bot.printerra.authorization.model;

import com.dtf.bot.printerra.authorization.enums.UserRole;
import java.util.UUID;

public record TokenIdentity(UUID userId, Long telegramId, UserRole role) {}
