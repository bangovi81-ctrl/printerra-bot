package model;

import java.time.Instant;
import java.util.UUID;

public record User(UUID userId,
                   Long telegramId,
                   String firstName,
                   String lastName,
                   String username,
                   boolean active,
                   Instant createdAt,
                   Instant updatedAt) {
}
