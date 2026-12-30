package service;

import dto.AccessRoleRequest;
import dto.AccessUserRequest;
import dto.DefaultExecutorRequest;
import dto.RegistrationRequest;
import enums.UserRole;
import exception.AccessConflictException;
import exception.AccessStorageException;
import exception.InvalidUserException;
import exception.UserNotAllowedException;
import model.AccessSettings;
import policy.RegistrationAccessPolicy;
import validation.UserValidator;

import java.util.Set;

public final class AccessAdminSmokeChecks {
    public static void main(String[] args) {
        runAll();
        System.out.println("Access administration smoke checks passed");
    }

    public static void runAll() {
        var repo = new RegistrationSmokeChecks.InMemoryRepository();
        var store = new RegistrationSmokeChecks.MemorySettings();
        var policy = new RegistrationAccessPolicy(store, () -> AccessSettings.bootstrap(Set.of(101L, 202L, 303L), 202L, Set.of(101L), Set.of()));
        var auth = new RegistrationService(repo, new UserValidator(), policy);
        var admin = new AccessAdministrationService(policy, repo);
        expect(UserNotAllowedException.class, () -> admin.list(101L)); // Not registered yet.
        auth.registerOrGet(new RegistrationRequest(101L, "Admin", null, null));
        auth.registerOrGet(new RegistrationRequest(202L, "Executor", null, null));
        auth.registerOrGet(new RegistrationRequest(303L, "Employee", null, null));
        expect(UserNotAllowedException.class, () -> admin.list(303L));
        expect(UserNotAllowedException.class, () -> admin.add(202L, new AccessUserRequest("404", "ADMIN")));
        check(admin.list(101L).users().size() == 3, "Initial roster");
        admin.add(101L, new AccessUserRequest("404", "USER"));
        check(admin.list(101L).users().stream().anyMatch(u -> u.telegramId().equals("404") && !u.registered()), "New user appears before login");
        check(!auth.isUserAllowed(404L), "Not registered");
        var user = auth.registerOrGet(new RegistrationRequest(404L, "New", null, null));
        check(user.role() == UserRole.USER, "Allowed first login");
        admin.changeRole(101L, "404", new AccessRoleRequest("EXECUTOR"));
        check(auth.getUserByTelegramId(404L).role() == UserRole.EXECUTOR, "Role immediately updates");
        // Default may be demoted or removed; the designation clears automatically.
        admin.changeRole(101L, "202", new AccessRoleRequest("USER"));
        check(admin.list(101L).defaultExecutorId() == null, "Demotion clears default");
        check(auth.getDefaultExecutorId() == 101L, "Admin fallback");
        admin.changeRole(101L, "202", new AccessRoleRequest("EXECUTOR"));
        admin.setDefaultExecutor(101L, new DefaultExecutorRequest("202"));
        admin.remove(101L, "202");
        check(admin.list(101L).defaultExecutorId() == null, "Removal clears default");
        check(auth.getDefaultExecutorId() == 101L, "Admin fallback after removal");
        admin.add(101L, new AccessUserRequest("202", "EXECUTOR"));
        expect(AccessConflictException.class, () -> admin.remove(101L, "101"));
        expect(AccessConflictException.class, () -> admin.changeRole(101L, "101", new AccessRoleRequest("USER")));
        admin.setDefaultExecutor(101L, new DefaultExecutorRequest("404"));
        check(auth.getDefaultExecutorId() == 404L, "New default");
        admin.remove(101L, "202");
        expect(UserNotAllowedException.class, () -> auth.getUserByTelegramId(202L));
        check(repo.users.containsKey(202L), "Profile retained");
        admin.add(101L, new AccessUserRequest("202", "ADMIN"));
        check(auth.getUserByTelegramId(202L).role() == UserRole.ADMIN, "Regrant with new role");
        check(admin.list(202L).users().size() == 4, "New admin can manage users");
        expect(InvalidUserException.class, () -> admin.add(101L, new AccessUserRequest("1\nTELEGRAM_ADMIN_IDS=2", "USER")));
        admin.remove(101L, "202");
        expect(UserNotAllowedException.class, () -> admin.remove(202L, "303"));
        var reopened = new RegistrationAccessPolicy(store, () -> {
            throw new AssertionError("Bootstrap replaced existing data");
        });
        check(reopened.getExecutorUserId() == 404L && !reopened.isAllowed(202L), "Reloaded saved settings");
        var failing = new RegistrationAccessPolicy(new repository.AccessSettingsPort() {
            public AccessSettings loadOrInitialize(java.util.function.Supplier<AccessSettings> initial) {
                return policy.snapshot();
            }

            public void save(AccessSettings next) {
                throw new AccessStorageException("Disk failure", null);
            }
        }, policy::snapshot);
        var failingAdmin = new AccessAdministrationService(failing, repo);
        expect(AccessStorageException.class, () -> failingAdmin.add(101L, new AccessUserRequest("505", "USER")));
        check(!failing.isAllowed(505L), "Failed persistence does not grant permission");

        // Admin-only application: no USER, no EXECUTOR, no designation at bootstrap.
        var loneRepo = new RegistrationSmokeChecks.InMemoryRepository();
        var loneStore = new RegistrationSmokeChecks.MemorySettings();
        var lonePolicy = new RegistrationAccessPolicy(loneStore, () -> AccessSettings.bootstrap(Set.of(808L), null, Set.of(808L), Set.of()));
        var loneAuth = new RegistrationService(loneRepo, new UserValidator(), lonePolicy);
        var loneAdmin = new AccessAdministrationService(lonePolicy, loneRepo);
        check(loneAuth.getDefaultExecutorId() == 808L, "Allowed admin before first login");
        loneAuth.registerOrGet(new RegistrationRequest(808L, "Admin", null, null));
        check(loneAdmin.list(808L).defaultExecutorId() == null && loneAdmin.list(808L).users().size() == 1, "Admin-only roster");
        expect(AccessConflictException.class, () -> loneAdmin.remove(808L, "808"));
        expect(AccessConflictException.class, () -> loneAdmin.changeRole(808L, "808", new AccessRoleRequest("EXECUTOR")));
        expect(IllegalArgumentException.class, () -> new AccessSettings(java.util.Map.of(808L, UserRole.USER), null));
        expect(IllegalArgumentException.class, () -> AccessSettings.bootstrap(Set.of(808L), null, Set.of(), Set.of()));
        loneAdmin.add(808L, new AccessUserRequest("909", "EXECUTOR"));
        // Unregistered executor is not picked by default.
        check(loneAuth.getDefaultExecutorId() == 808L, "No default: route to admin");
        loneAuth.registerOrGet(new RegistrationRequest(909L, "Exec", null, null));
        loneAdmin.setDefaultExecutor(808L, new DefaultExecutorRequest("909"));
        check(loneAuth.getDefaultExecutorId() == 909L, "Configured active executor");
        loneRepo.deactivate(909L);
        check(loneAuth.getDefaultExecutorId() == 808L, "Inactive executor falls back");
        expect(InvalidUserException.class, () -> loneAdmin.setDefaultExecutor(808L, new DefaultExecutorRequest(null)));
        loneAdmin.setDefaultExecutor(808L, new DefaultExecutorRequest(""));
        check(loneAdmin.list(808L).defaultExecutorId() == null, "Explicit clear");
        loneAdmin.remove(808L, "909");
        check(loneAdmin.list(808L).users().size() == 1, "Can remove last executor");
        var newPolicy = new RegistrationAccessPolicy(loneStore, () -> {
            throw new AssertionError("Bootstrap replaced settings");
        });
        check(newPolicy.snapshot().defaultExecutorId() == null, "Null default persisted");
        check(newPolicy.resolveRole(808L) == UserRole.ADMIN, "Admin role preserved");
        // Prefer an active admin over an admin who never registered.
        loneAdmin.add(808L, new AccessUserRequest("707", "ADMIN"));
        check(loneAuth.getDefaultExecutorId() == 808L, "Prefer active admin");
        loneAuth.registerOrGet(new RegistrationRequest(707L, "Second", null, null));
        check(loneAuth.getDefaultExecutorId() == 707L, "Deterministic fallback among active admins");
        loneAdmin.remove(808L, "707");
        check(loneAuth.getDefaultExecutorId() == 808L, "Fallback follows current allowlist");
    }

    static void check(boolean v, String message) {
        if (!v) throw new AssertionError(message);
    }

    static void expect(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) return;
            throw new AssertionError("Wrong exception", e);
        }
        throw new AssertionError("Expected " + type.getName());
    }
}
