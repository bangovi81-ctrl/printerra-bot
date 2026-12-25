package dto;

import enums.UserRole;

import java.util.UUID;

public record RegistrationResponse(
        UUID userId,
        Long telegramId,
        String firstName,
        String lastName,
        String username,
        UserRole role,
        boolean active
) {
}