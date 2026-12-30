package service;

import api.RegistrationApi;
import dto.RegistrationRequest;
import dto.RegistrationResponse;
import enums.UserRole;
import exception.UserInactiveException;
import exception.UserNotAllowedException;
import exception.UserNotFoundException;
import model.User;
import policy.RegistrationAccessPolicy;
import repository.UserRepositoryPort;
import validation.UserValidator;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
        // Legacy endpoint: return the effective recipient for NEW orders, not the optional UI designation.
        // Registration is the single authoritative source of allowed recipients.
        synchronized (accessPolicy) {
            var settings = accessPolicy.snapshot();
            Long configured = settings.defaultExecutorId();
            if (configured != null && userRepository.findByTelegramId(configured).map(User::active).orElse(false)) {
                return configured;
            }
            Set<Long> admins = settings.roles().entrySet().stream()
                    .filter(entry -> entry.getValue() == UserRole.ADMIN)
                    .map(java.util.Map.Entry::getKey).collect(Collectors.toSet());
            var profiles = userRepository.findProfiles(admins);
            var active = admins.stream().filter(id -> {
                User profile = profiles.get(id);
                return profile != null && profile.active();
            }).min(Long::compare);
            if (active.isPresent()) return active.get();
            // The allowlist always contains an ADMIN, even before their first login.
            // Prefer an administrator who has not registered over a known inactive profile.
            return admins.stream().filter(id -> !profiles.containsKey(id)).min(Long::compare)
                    .orElseGet(() -> admins.stream().min(Long::compare).orElseThrow());
        }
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
