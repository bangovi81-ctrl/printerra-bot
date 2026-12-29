package com.dtf.bot.printerra.authorization.config;

import com.dtf.bot.printerra.authorization.api.AdminApi;
import com.dtf.bot.printerra.authorization.api.AuthorizationApi;
import com.dtf.bot.printerra.authorization.client.RegistrationClientAdapter;
import com.dtf.bot.printerra.authorization.security.JwtTokenAdapter;
import com.dtf.bot.printerra.authorization.security.RsaKeyLoader;
import com.dtf.bot.printerra.authorization.service.AdminService;
import com.dtf.bot.printerra.authorization.service.AuthorizationService;
import com.dtf.bot.printerra.authorization.spi.AccessTokenPort;
import com.dtf.bot.printerra.authorization.spi.AdminRegistrationPort;
import com.dtf.bot.printerra.authorization.spi.RegistrationPort;
import com.dtf.bot.printerra.authorization.spi.TelegramInitDataPort;
import com.dtf.bot.printerra.authorization.telegram.TelegramInitDataAdapter;
import com.dtf.bot.printerra.authorization.telegram.TelegramSignatureValidator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthorizationProperties.class)
public class AuthorizationConfig {
    @Bean
    Clock authorizationClock() {
        return Clock.systemUTC();
    }

    @Bean
    TelegramInitDataPort telegramInitDataPort(AuthorizationProperties properties, Clock clock) {
        var validator = new TelegramSignatureValidator(properties.telegramBotToken(),
                properties.initDataMaxAge(), clock);
        return new TelegramInitDataAdapter(validator);
    }

    @Bean
    RegistrationClientAdapter registrationPort(AuthorizationProperties properties) {
        String secret = properties.registrationToken();
        if (secret == null || secret.length() < 32 || secret.startsWith("REPLACE_") || secret.codePoints().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("REGISTRATION_AUTHORIZATION_TOKEN must contain at least 32 characters without whitespace");
        }

        URI base = URI.create(properties.registrationBaseUrl());
        if (!("http".equals(base.getScheme()) || "https".equals(base.getScheme()))
                || base.getHost() == null || base.getUserInfo() != null
                || base.getRawQuery() != null || base.getRawFragment() != null
                || !(base.getPath().isEmpty() || "/".equals(base.getPath()))) {
            throw new IllegalArgumentException("REGISTRATION_BASE_URL must be an HTTP(S) origin without a path");
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        RestClient client = RestClient.builder()
                .baseUrl(base.toString())
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + secret)
                .build();
        return new RegistrationClientAdapter(client);
    }

    @Bean
    AccessTokenPort accessTokenPort(AuthorizationProperties properties, Clock clock) {
        var keys = RsaKeyLoader.load(Path.of(properties.jwtPrivateKeyPath()),
                Path.of(properties.jwtPublicKeyPath()));
        return new JwtTokenAdapter(keys, properties.jwtIssuer(),
                properties.jwtAudience(), properties.jwtTtl(), clock);
    }

    @Bean
    AdminApi adminApi(AuthorizationApi auth,AdminRegistrationPort registration){
        return new AdminService(auth,registration);
    }

    @Bean
    AuthorizationApi authorizationApi(TelegramInitDataPort telegramPort,
                                      RegistrationPort registrationPort,
                                      AccessTokenPort tokenPort) {
        return new AuthorizationService(telegramPort, registrationPort, tokenPort);
    }
}
