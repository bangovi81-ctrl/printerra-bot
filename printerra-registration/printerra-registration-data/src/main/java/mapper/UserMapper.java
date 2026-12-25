package mapper;

import entity.UserEntity;
import model.User;

import java.util.Objects;

public class UserMapper {

    public UserEntity toEntity(User user) {

        Objects.requireNonNull(user, "User cannot be null");

        UserEntity entity = new UserEntity();

        entity.setUserId(user.userId());
        entity.setTelegramId(user.telegramId());
        entity.setFirstName(user.firstName());
        entity.setLastName(user.lastName());
        entity.setUsername(user.username());
        entity.setActive(user.active());
        entity.setCreatedAt(user.createdAt());
        entity.setUpdatedAt(user.updatedAt());

        return entity;
    }

    public User toDomain(UserEntity entity) {

        Objects.requireNonNull(entity, "UserEntity cannot be null");

        return new User(
                entity.getUserId(),
                entity.getTelegramId(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getUsername(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}