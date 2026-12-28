package com.dtf.bot.printerra.authorization.security;

import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import com.dtf.bot.printerra.authorization.model.TokenIdentity;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenAdapterTest {
    private static RsaKeyLoader.Keys keys;
    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");
    private static final String ISSUER = "https://printerra.internal/authorization";

    @BeforeAll
    static void generateKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        keys = new RsaKeyLoader.Keys((RSAPublicKey) pair.getPublic(), (RSAPrivateKey) pair.getPrivate());
    }

    @Test
    void verifiesLegitimateTokenAndRejectsChangedSignature() {
        var adapter = adapter(NOW, ISSUER, "printerra-api");
        var expected = new TokenIdentity(UUID.randomUUID(), 101L, UserRole.EXECUTOR);
        var issued = adapter.issue(expected);
        assertEquals(900L, issued.expiresInSeconds());
        assertEquals(expected, adapter.verify(issued.value()));

        String[] parts = issued.value().split("\\.");
        parts[2] = (parts[2].startsWith("A") ? "B" : "A") + parts[2].substring(1);
        assertThrows(InvalidAccessTokenException.class, () -> adapter.verify(String.join(".", parts)));
        assertThrows(InvalidAccessTokenException.class, () -> adapter.verify("not-a-jwt"));
        assertThrows(InvalidAccessTokenException.class, () -> adapter.verify(null));
    }

    @Test
    void rejectsExpiredWrongAudienceAndWrongIssuer() {
        var login = adapter(NOW, ISSUER, "printerra-api");
        var token = login.issue(new TokenIdentity(UUID.randomUUID(), 101L, UserRole.USER)).value();
        assertThrows(InvalidAccessTokenException.class,
                () -> adapter(NOW.plusSeconds(900), ISSUER, "printerra-api").verify(token));
        assertThrows(InvalidAccessTokenException.class,
                () -> adapter(NOW, ISSUER, "other-api").verify(token));
        assertThrows(InvalidAccessTokenException.class,
                () -> adapter(NOW, "https://other.example", "printerra-api").verify(token));
    }

    private JwtTokenAdapter adapter(Instant now, String issuer, String audience) {
        return new JwtTokenAdapter(keys, issuer, audience, Duration.ofMinutes(15), Clock.fixed(now, ZoneOffset.UTC));
    }
}
