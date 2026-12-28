package com.dtf.bot.printerra.authorization.model;

import com.dtf.bot.printerra.authorization.enums.UserRole;
import java.util.UUID;

/** JSON contract of RegistrationResponse; no dependency on Registration's Java modules. */
public record UserProfile(
        UUID userId,
        Long telegramId,
        String firstName,
        String lastName,
        String username,
        UserRole role,
        boolean active
) {}
