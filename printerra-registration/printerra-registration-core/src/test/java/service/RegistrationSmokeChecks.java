package service;

import dto.RegistrationRequest;
import enums.UserRole;
import exception.InvalidUserException;
import exception.UserInactiveException;
import exception.UserNotAllowedException;
import exception.UserNotFoundException;
import model.AccessSettings;
import model.User;
import policy.RegistrationAccessPolicy;
import repository.AccessSettingsPort;
import repository.UserRepositoryPort;
import validation.UserValidator;

import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

/** Executable core smoke checks; no Spring or database required. */
public final class RegistrationSmokeChecks {
    public static void main(String[] args) {
        runAll();
    }

    public static void runAll() {
        var repository = new InMemoryRepository();
        var service = new RegistrationService(repository, new UserValidator(),
                new RegistrationAccessPolicy(new MemorySettings(),()->AccessSettings.bootstrap(Set.of(101L,202L,303L,404L),202L,Set.of(404L),Set.of())));

        check(!service.isUserAllowed(101L), "Not registered yet");
        expect(UserNotFoundException.class, () -> service.getUserByTelegramId(101L));
        expect(UserNotAllowedException.class,
                () -> service.registerOrGet(new RegistrationRequest(999L, "Unknown", null, null)));
        check(repository.users.isEmpty(), "Denied user is not saved");

        var first = service.registerOrGet(new RegistrationRequest(101L, "First", null, null));
        check(first.role() == UserRole.USER && first.active(), "Default role");
        Instant createdAt = repository.users.get(101L).createdAt();
        var repeated = service.registerOrGet(new RegistrationRequest(101L, "Renamed", "Last", "name"));
        check(first.userId().equals(repeated.userId()), "Stable UUID on repeat");
        check(repository.users.size() == 1, "No duplicate rows");
        check(repository.users.get(101L).createdAt().equals(createdAt), "Created timestamp preserved");
        check(service.isUserAllowed(101L), "Registered allowed user");
        check(service.getUserByTelegramId(101L).firstName().equals("Renamed"), "Profile updated");

        var executor = service.registerOrGet(new RegistrationRequest(202L, "Executor", null, null));
        check(executor.role() == UserRole.EXECUTOR, "Executor role");
        check(service.getDefaultExecutorId().equals(202L), "Default executor");

        repository.deactivate(101L);
        check(!service.isUserAllowed(101L), "Inactive user cannot enter");
        expect(UserInactiveException.class, () -> service.getUserByTelegramId(101L));
        expect(UserInactiveException.class,
                () -> service.registerOrGet(new RegistrationRequest(101L, "Cannot reactivate", null, null)));
        check(!repository.users.get(101L).active(), "No reactivation");

        expect(InvalidUserException.class, () -> service.registerOrGet(null));
        expect(InvalidUserException.class,
                () -> service.registerOrGet(new RegistrationRequest(0L, "Name", null, null)));
        expect(InvalidUserException.class,
                () -> service.registerOrGet(new RegistrationRequest(303L, " ", null, null)));
        expect(InvalidUserException.class,
                () -> service.registerOrGet(new RegistrationRequest(303L, "x".repeat(256), null, null)));
        expect(IllegalArgumentException.class, () -> AccessSettings.bootstrap(Set.of(101L),202L,Set.of(101L),Set.of()));
        check(!service.isUserAllowed(null) && !service.isUserAllowed(999L), "Invalid ID denied");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) return;
            throw new AssertionError("Expected " + type.getName(), error);
        }
        throw new AssertionError("Expected " + type.getName());
    }

    static class MemorySettings implements AccessSettingsPort {
        AccessSettings settings;
        public AccessSettings loadOrInitialize(Supplier<AccessSettings> initial){return settings==null?(settings=initial.get()):settings;}
        public void save(AccessSettings next){settings=next;}
    }

    static class InMemoryRepository implements UserRepositoryPort {
        final Map<Long, User> users = new HashMap<>();

        @Override
        public Optional<User> findById(UUID id) {
            return users.values().stream().filter(u -> u.userId().equals(id)).findFirst();
        }

        @Override
        public Optional<User> findByTelegramId(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public User upsertProfile(User user) {
            return users.compute(user.telegramId(), (id, existing) -> {
                if (existing == null) return user;
                if (!existing.active()) return existing;
                return new User(existing.userId(), id, user.firstName(), user.lastName(),
                        user.username(), true, existing.createdAt(), user.updatedAt());
            });
        }

        @Override
        public boolean existsByTelegramId(Long id) {
            return users.containsKey(id);
        }

        void deactivate(Long id) {
            users.computeIfPresent(id, (k, user) -> new User(user.userId(), id, user.firstName(), user.lastName(),
                    user.username(), false, user.createdAt(), user.updatedAt()));
        }
    }
}
