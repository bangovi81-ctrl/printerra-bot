package com.dtf.bot.printerra.authorization.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "app.authorization")
public record AuthorizationProperties(
        String telegramBotToken,
        Duration initDataMaxAge,
        String registrationBaseUrl,
        String registrationToken,
        String jwtPrivateKeyPath,
        String jwtPublicKeyPath,
        String jwtIssuer,
        String jwtAudience,
        Duration jwtTtl
) {
    @Override
    public String toString() {
        return "AuthorizationProperties[REDACTED]";
    }
}
