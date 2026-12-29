package service;

import api.RegistrationApi;
import dto.RegistrationRequest;
import dto.RegistrationResponse;
import exception.UserInactiveException;
import exception.UserNotAllowedException;
import exception.UserNotFoundException;
import model.User;
import policy.RegistrationAccessPolicy;
import repository.UserRepositoryPort;
import validation.UserValidator;

import java.time.Instant;
import java.util.UUID;

public class RegistrationService implements RegistrationApi {
    private final UserRepositoryPort userRepository;
    private final UserValidator userValidator;
    private final RegistrationAccessPolicy accessPolicy;

    public RegistrationService(UserRepositoryPort userRepository,
                               UserValidator userValidator,
                               RegistrationAccessPolicy accessPolicy) {
        this.userRepository = userRepository;
        this.userValidator = userValidator;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public RegistrationResponse registerOrGet(RegistrationRequest request) {
        synchronized (accessPolicy) {
            userValidator.validate(request);
            requireAllowed(request.telegramId());

            Instant now = Instant.now();
            User candidate = new User(UUID.randomUUID(), request.telegramId(),
                    request.firstName(), request.lastName(), request.username(),
                    true, now, now);
            User savedUser = userRepository.upsertProfile(candidate);
            requireActive(savedUser);
            return toResponse(savedUser);
        }
    }

    @Override
    public RegistrationResponse getUserByTelegramId(Long telegramId) {
        synchronized (accessPolicy) {
            userValidator.validateTelegramId(telegramId);
            requireAllowed(telegramId);
            User user = userRepository.findByTelegramId(telegramId)
                    .orElseThrow(() -> new UserNotFoundException("Пользователь не найден: " + telegramId));
            requireActive(user);
            return toResponse(user);
        }
    }

    @Override
    public boolean isUserAllowed(Long telegramId) {
        synchronized (accessPolicy) {
            return accessPolicy.isAllowed(telegramId)
                    && userRepository.findByTelegramId(telegramId).map(User::active).orElse(false);
        }
    }

    @Override
    public Long getDefaultExecutorId() {
        return accessPolicy.getExecutorUserId();
    }

    private void requireAllowed(Long telegramId) {
        if (!accessPolicy.isAllowed(telegramId)) {
            throw new UserNotAllowedException("Доступ запрещён");
        }
    }

    private void requireActive(User user) {
        if (!user.active()) {
            throw new UserInactiveException("Пользователь деактивирован");
        }
    }

    private RegistrationResponse toResponse(User user) {
        return new RegistrationResponse(user.userId(), user.telegramId(), user.firstName(),
                user.lastName(), user.username(), accessPolicy.resolveRole(user.telegramId()),
                user.active());
    }
}
