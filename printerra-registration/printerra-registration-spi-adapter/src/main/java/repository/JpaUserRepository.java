package repository;

import entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface JpaUserRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByTelegramId(Long telegramId);

    boolean existsByTelegramId(Long telegramId);

    java.util.List<UserEntity> findByTelegramIdIn(java.util.Collection<Long> ids);

    // PostgreSQL: атомарная регистрация по уникальному Telegram ID.
    // Повторный вход обновляет профиль, но не меняет userId или createdAt.
    // Заблокированного пользователя нельзя активировать повторной регистрацией.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO users (user_id, telegram_id, first_name, last_name, username,
                               active, created_at, updated_at)
            VALUES (:userId, :telegramId, :firstName, :lastName, :username,
                    :active, :createdAt, :updatedAt)
            ON CONFLICT (telegram_id) DO UPDATE
            SET first_name = EXCLUDED.first_name,
                last_name = EXCLUDED.last_name,
                username = EXCLUDED.username,
                updated_at = GREATEST(users.updated_at, EXCLUDED.updated_at)
            WHERE users.active = TRUE
            """, nativeQuery = true)
    void upsertProfile(
            @Param("userId") UUID userId,
            @Param("telegramId") Long telegramId,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("username") String username,
            @Param("active") boolean active,
            @Param("createdAt") Instant createdAt,
            @Param("updatedAt") Instant updatedAt
    );
}
