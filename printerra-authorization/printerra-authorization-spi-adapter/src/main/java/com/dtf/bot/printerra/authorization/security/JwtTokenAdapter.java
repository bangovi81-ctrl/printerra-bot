package com.dtf.bot.printerra.authorization.security;

import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import com.dtf.bot.printerra.authorization.model.IssuedToken;
import com.dtf.bot.printerra.authorization.model.TokenIdentity;
import com.dtf.bot.printerra.authorization.spi.AccessTokenPort;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class JwtTokenAdapter implements AccessTokenPort {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final String issuer;
    private final String audience;
    private final Duration ttl;
    private final Clock clock;

    public JwtTokenAdapter(RsaKeyLoader.Keys keys, String issuer, String audience, Duration ttl, Clock clock) {
        if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank()) {
            throw new IllegalArgumentException("JWT issuer and audience required");
        }
        if (ttl == null || ttl.compareTo(Duration.ofSeconds(60)) < 0
                || ttl.compareTo(Duration.ofHours(1)) > 0 || ttl.getNano() != 0) {
            throw new IllegalArgumentException("JWT TTL must be from 60 to 3600 whole seconds");
        }
        this.issuer = issuer;
        this.audience = audience;
        this.ttl = ttl;
        this.clock = Objects.requireNonNull(clock);
        this.encoder = NimbusJwtEncoder.withKeyPair(keys.publicKey(), keys.privateKey()).build();
        NimbusJwtDecoder nimbus = NimbusJwtDecoder.withPublicKey(keys.publicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256).build();
        JwtTimestampValidator timeValidator = new JwtTimestampValidator(Duration.ZERO);
        timeValidator.setClock(clock);
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timeValidator,
                new JwtIssuerValidator(issuer)));
        this.decoder = nimbus;
    }

    @Override
    public IssuedToken issue(TokenIdentity identity) {
        Objects.requireNonNull(identity);
        if (identity.userId() == null || identity.telegramId() == null || identity.telegramId() <= 0
                || identity.role() == null) throw new IllegalArgumentException("Invalid identity");
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        var claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(identity.userId().toString())
                .audience(List.of(audience))
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(now.plus(ttl))
                .id(UUID.randomUUID().toString())
                .claim("telegram_id", identity.telegramId().toString())
                .claim("role", identity.role().name())
                .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build();
        return new IssuedToken(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(),
                ttl.toSeconds());
    }

    @Override
    public TokenIdentity verify(String token) {
        if (token == null || token.length() > 4096
                || !token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            throw invalid();
        }
        try {
            Jwt jwt = decoder.decode(token);
            Instant now = clock.instant();
            if (jwt.getAudience() == null || !jwt.getAudience().contains(audience)
                    || !"JWT".equals(jwt.getHeaders().get("typ"))
                    || jwt.getExpiresAt() == null || !now.isBefore(jwt.getExpiresAt())
                    || jwt.getIssuedAt() == null || jwt.getIssuedAt().isAfter(now.plusSeconds(30))
                    || !jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                    || jwt.getExpiresAt().isAfter(jwt.getIssuedAt().plus(Duration.ofHours(1)))) {
                throw invalid();
            }
            String telegram = jwt.getClaimAsString("telegram_id");
            String role = jwt.getClaimAsString("role");
            if (telegram == null || role == null || jwt.getSubject() == null) throw invalid();
            long telegramId = Long.parseLong(telegram);
            if (telegramId <= 0) throw invalid();
            return new TokenIdentity(UUID.fromString(jwt.getSubject()), telegramId, UserRole.valueOf(role));
        } catch (JwtException | IllegalArgumentException | ClassCastException ex) {
            throw invalid();
        }
    }

    private static InvalidAccessTokenException invalid() {
        return new InvalidAccessTokenException("Недействительный или просроченный токен");
    }
}
