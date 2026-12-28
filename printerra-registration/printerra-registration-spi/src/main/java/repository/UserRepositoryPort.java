package repository;

import model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {

    Optional<User> findById(UUID userId);

    Optional<User> findByTelegramId(Long telegramId);

    User upsertProfile(User user);

    boolean existsByTelegramId(Long telegramId);
}
