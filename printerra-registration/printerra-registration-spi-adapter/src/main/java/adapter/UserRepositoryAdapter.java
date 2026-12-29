package adapter;

import mapper.UserMapper;
import model.User;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import repository.JpaUserRepository;
import repository.UserRepositoryPort;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class UserRepositoryAdapter implements UserRepositoryPort {
    private final JpaUserRepository jpaRepository;
    private final UserMapper userMapper;

    public UserRepositoryAdapter(JpaUserRepository jpaRepository, UserMapper userMapper) {
        this.jpaRepository = jpaRepository;
        this.userMapper = userMapper;
    }

    @Override
    public Optional<User> findById(UUID userId) {
        return jpaRepository.findById(userId).map(userMapper::toDomain);
    }

    @Override
    public Optional<User> findByTelegramId(Long telegramId) {
        return jpaRepository.findByTelegramId(telegramId).map(userMapper::toDomain);
    }

    @Override
    @Transactional
    public User upsertProfile(User user) {
        jpaRepository.upsertProfile(user.userId(), user.telegramId(), user.firstName(),
                user.lastName(), user.username(), user.active(), user.createdAt(), user.updatedAt());
        return findByTelegramId(user.telegramId())
                .orElseThrow(() -> new IllegalStateException("User was not persisted"));
    }

    @Override
    public java.util.Map<Long,User> findProfiles(java.util.Set<Long> ids){
        if(ids.isEmpty())return java.util.Map.of();
        return jpaRepository.findByTelegramIdIn(ids).stream().map(userMapper::toDomain)
                .collect(java.util.stream.Collectors.toMap(User::telegramId,user->user));
    }

    @Override
    public boolean existsByTelegramId(Long telegramId) {
        return jpaRepository.existsByTelegramId(telegramId);
    }
}
