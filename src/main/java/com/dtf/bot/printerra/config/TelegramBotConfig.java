package com.dtf.bot.printerra.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.HashSet;
import java.util.Set;

@Configuration
@ConfigurationProperties(prefix = "app.telegram")
@Validated
@Getter
@Setter
public class TelegramBotConfig {

    @NotBlank
    private String token;

    @NotEmpty
    private Set<@Positive Long> allowedUserIds = new HashSet<>();

    @NotNull
    @Positive
    private Long executorUserId;

    @AssertTrue(message = "Telegram ID исполнителя должен быть в списке разрешённых пользователей")
    public boolean isExecutorAllowed() {
        return executorUserId != null && allowedUserIds != null
                && allowedUserIds.contains(executorUserId);
    }

    @Bean
    public TelegramClient telegramClient() {

        return new OkHttpTelegramClient(token);
    }

    public boolean isAuthorized(Long userId) {

        return userId != null
                && allowedUserIds.contains(userId);
    }
}