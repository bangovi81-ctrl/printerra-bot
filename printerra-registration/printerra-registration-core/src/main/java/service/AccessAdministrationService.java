package service;

import api.AccessAdministrationApi;
import dto.*;
import enums.UserRole;
import exception.AccessConflictException;
import exception.InvalidUserException;
import exception.UserNotAllowedException;
import exception.UserNotFoundException;
import model.AccessSettings;
import model.User;
import policy.RegistrationAccessPolicy;
import repository.UserRepositoryPort;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class AccessAdministrationService implements AccessAdministrationApi {
    private final RegistrationAccessPolicy policy;
    private final UserRepositoryPort users;

    public AccessAdministrationService(RegistrationAccessPolicy policy, UserRepositoryPort users) {
        this.policy = policy;
        this.users = users;
    }

    private void requireAdmin(long actor) {
        if (!policy.isAllowed(actor) || policy.resolveRole(actor) != UserRole.ADMIN ||
                !users.findByTelegramId(actor).map(User::active).orElse(false))
            throw new UserNotAllowedException("Требуется активный ADMIN");
    }

    @Override
    public AccessDirectoryResponse list(long actor) {
        synchronized (policy) {
            requireAdmin(actor);
            var snapshot = policy.snapshot();
            var profiles = users.findProfiles(snapshot.roles().keySet());
            var result = snapshot.roles().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry -> {
                User profile = profiles.get(entry.getKey());
                return new AccessUserResponse(entry.getKey().toString(), entry.getValue(),
                        profile == null ? null : profile.firstName(), profile == null ? null : profile.lastName(),
                        profile == null ? null : profile.username(), profile != null, profile != null && profile.active());
            }).toList();
            return new AccessDirectoryResponse(Objects.toString(snapshot.defaultExecutorId(), null), result);
        }
    }

    @Override
    public void add(long actor, AccessUserRequest request) {
        synchronized (policy) {
            requireAdmin(actor);
            if (request == null) throw invalid();
            long id = id(request.telegramId());
            UserRole role = role(request.role());
            var old = policy.snapshot();
            if (old.roles().containsKey(id)) throw new AccessConflictException("Пользователь уже добавлен");
            if (old.roles().size() >= AccessSettings.MAX_USERS)
                throw new AccessConflictException("Достигнут лимит пользователей");
            var next = new HashMap<>(old.roles());
            next.put(id, role);
            policy.replace(new AccessSettings(next, old.defaultExecutorId()));
        }
    }

    @Override
    public void changeRole(long actor, String raw, AccessRoleRequest request) {
        synchronized (policy) {
            requireAdmin(actor);
            long id = id(raw);
            if (request == null) throw invalid();
            UserRole role = role(request.role());
            var old = policy.snapshot();
            requireExists(old, id);
            if (id == actor && role != UserRole.ADMIN) throw new AccessConflictException("Нельзя изменить свою роль");
            if (old.roles().get(id) == role) return;
            var next = new HashMap<>(old.roles());
            next.put(id, role);
            Long designated = Objects.equals(old.defaultExecutorId(), id) && AccessSettings.canExecute(role)
                    ? null : old.defaultExecutorId();
            policy.replace(new AccessSettings(next, designated));
        }
    }

    @Override
    public void remove(long actor, String raw) {
        synchronized (policy) {
            requireAdmin(actor);
            long id = id(raw);
            var old = policy.snapshot();
            requireExists(old, id);
            if (id == actor) throw new AccessConflictException("Нельзя удалить собственный доступ");
            var next = new HashMap<>(old.roles());
            next.remove(id);
            // Keep the DB profile and order history; clear a removed default automatically.
            Long designated = Objects.equals(old.defaultExecutorId(), id) ? null : old.defaultExecutorId();
            policy.replace(new AccessSettings(next, designated));
        }
    }

    @Override
    public void setDefaultExecutor(long actor, DefaultExecutorRequest request) {
        synchronized (policy) {
            requireAdmin(actor);
            if (request == null || request.telegramId() == null) throw invalid();
            var old = policy.snapshot();
            // An explicit empty string clears the optional designation; absent/null is invalid.
            if (request.telegramId().isEmpty()) {
                if (old.defaultExecutorId() != null) policy.replace(new AccessSettings(old.roles(), null));
                return;
            }
            long id = id(request.telegramId());
            requireExists(old, id);
            if (AccessSettings.canExecute(old.roles().get(id)))
                throw new AccessConflictException("Нужна роль EXECUTOR или ADMIN");
            if (!users.findByTelegramId(id).map(User::active).orElse(false))
                throw new AccessConflictException("Исполнитель должен сначала войти в приложение");
            if (!Objects.equals(old.defaultExecutorId(), id)) policy.replace(new AccessSettings(old.roles(), id));
        }
    }

    private static void requireExists(AccessSettings settings, long id) {
        if (!settings.roles().containsKey(id)) throw new UserNotFoundException("Пользователь не найден");
    }

    private static long id(String raw) {
        if (raw == null || !raw.matches("[1-9][0-9]{0,15}")) throw invalid();
        long id = Long.parseLong(raw);
        if (AccessSettings.validId(id)) throw invalid();
        return id;
    }

    private static UserRole role(String raw) {
        try {
            return UserRole.valueOf(raw);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw invalid();
        }
    }

    private static InvalidUserException invalid() {
        return new InvalidUserException("Некорректный Telegram ID или роль");
    }
}
