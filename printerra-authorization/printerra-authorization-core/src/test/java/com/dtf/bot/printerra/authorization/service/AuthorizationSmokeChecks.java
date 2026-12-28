package com.dtf.bot.printerra.authorization.service;

import com.dtf.bot.printerra.authorization.dto.TelegramLoginRequest;
import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.*;
import com.dtf.bot.printerra.authorization.model.*;
import com.dtf.bot.printerra.authorization.spi.*;
import java.util.UUID;

public class AuthorizationSmokeChecks {
    public static void main(String[] args) {
        runAll();
        System.out.println("Authorization core smoke checks passed");
    }

    public static void runAll() {
        UUID id = UUID.randomUUID();
        TelegramUser verified = new TelegramUser(101L, "Demo", null, null);
        UserProfile profile = new UserProfile(id, 101L, "Demo", null, null, UserRole.EXECUTOR, true);
        var registration = new FakeRegistration(profile);
        var tokens = new FakeTokens();
        TelegramInitDataPort verifier = raw -> {
            if (!"verified-init-data".equals(raw)) throw new InvalidInitDataException("Invalid");
            return verified;
        };
        var service = new AuthorizationService(verifier, registration, tokens);

        expect(InvalidRequestException.class, () -> service.login(null));
        expect(InvalidInitDataException.class, () -> service.login(new TelegramLoginRequest("forged")));
        check(registration.calls == 0 && tokens.issued == 0, "Invalid credentials must not reach Registration");

        var result = service.login(new TelegramLoginRequest("verified-init-data"));
        check(result.user().userId().equals(id), "Identity comes from Registration");
        check(result.user().role() == UserRole.EXECUTOR, "Role comes from Registration");
        check(result.expiresIn() == 900 && result.tokenType().equals("Bearer"), "Session response");
        check(registration.calls == 1 && tokens.issued == 1, "Exactly one issuance");
        check(service.me(result.accessToken()).equals(profile), "Current profile");
        expect(InvalidAccessTokenException.class, () -> service.me("fake-token"));

        registration.profile = new UserProfile(id, 101L, "Demo", null, null, UserRole.USER, true);
        expect(InvalidAccessTokenException.class, () -> service.me(result.accessToken()));
        registration.profile = new UserProfile(id, 101L, "Demo", null, null, UserRole.EXECUTOR, false);
        expect(AccessDeniedException.class, () -> service.login(new TelegramLoginRequest("verified-init-data")));
        expect(AccessDeniedException.class, () -> service.me(result.accessToken()));
        check(tokens.issued == 1, "Blocked account did not receive a new token");

        registration.profile = new UserProfile(id, 999L, "Demo", null, null, UserRole.USER, true);
        expect(RegistrationUnavailableException.class,
                () -> service.login(new TelegramLoginRequest("verified-init-data")));
        registration.profile = null;
        expect(RegistrationUnavailableException.class,
                () -> service.login(new TelegramLoginRequest("verified-init-data")));
        check(tokens.issued == 1, "Invalid upstream reply did not receive a token");
    }

    private static class FakeRegistration implements RegistrationPort {
        UserProfile profile;
        int calls;
        FakeRegistration(UserProfile profile) { this.profile = profile; }
        public UserProfile registerOrGet(TelegramUser user) {
            calls++;
            check(user.telegramId().equals(101L), "Registration receives verified identity");
            return profile;
        }
        public UserProfile getUserByTelegramId(Long id) { return profile; }
    }

    private static class FakeTokens implements AccessTokenPort {
        TokenIdentity identity;
        int issued;
        public IssuedToken issue(TokenIdentity identity) {
            issued++;
            this.identity = identity;
            return new IssuedToken("test-only-token", 900);
        }
        public TokenIdentity verify(String value) {
            if (!"test-only-token".equals(value)) throw new InvalidAccessTokenException("Invalid");
            return identity;
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try { action.run(); }
        catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw new AssertionError("Unexpected exception " + ex.getClass(), ex);
        }
        throw new AssertionError("Expected " + type.getName());
    }
}
