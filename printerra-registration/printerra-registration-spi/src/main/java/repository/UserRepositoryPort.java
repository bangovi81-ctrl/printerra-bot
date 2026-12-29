package repository;

import model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {

    Optional<User> findById(UUID userId);

    Optional<User> findByTelegramId(Long telegramId);

    User upsertProfile(User user);

    boolean existsByTelegramId(Long telegramId);

    default java.util.Map<Long,User> findProfiles(java.util.Set<Long> ids){
        java.util.Map<Long,User> profiles=new java.util.HashMap<>();
        ids.forEach(id->findByTelegramId(id).ifPresent(user->profiles.put(id,user)));
        return profiles;
    }
}
