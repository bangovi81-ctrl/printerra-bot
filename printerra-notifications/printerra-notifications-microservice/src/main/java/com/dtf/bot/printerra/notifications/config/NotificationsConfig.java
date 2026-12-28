package com.dtf.bot.printerra.notifications.config;

import com.dtf.bot.printerra.notifications.api.*;
import com.dtf.bot.printerra.notifications.client.OrdersClientAdapter;
import com.dtf.bot.printerra.notifications.mapper.NotificationMapper;
import com.dtf.bot.printerra.notifications.repository.JdbcNotificationRepositoryAdapter;
import com.dtf.bot.printerra.notifications.scheduler.NotificationWorker;
import com.dtf.bot.printerra.notifications.security.InternalRequestFilter;
import com.dtf.bot.printerra.notifications.service.*;
import com.dtf.bot.printerra.notifications.spi.*;
import com.dtf.bot.printerra.notifications.telegram.*;
import com.dtf.bot.printerra.notifications.validation.NotificationValidator;
import okhttp3.OkHttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(NotificationsProperties.class)
public class NotificationsConfig {
    @Bean
    Clock notificationsClock() { return Clock.systemUTC(); }

    @Bean
    NotificationRepositoryPort notificationRepository(NamedParameterJdbcTemplate jdbc) {
        return new JdbcNotificationRepositoryAdapter(jdbc);
    }

    @Bean
    NotificationMapper notificationMapper() { return new NotificationMapper(); }

    @Bean
    NotificationValidator notificationValidator() { return new NotificationValidator(); }

    @Bean
    NotificationMessageFactory notificationMessageFactory() { return new NotificationMessageFactory(); }

    @Bean
    NotificationKeyboardFactory notificationKeyboardFactory() { return new NotificationKeyboardFactory(); }

    @Bean
    NotificationsApi notificationsApi(NotificationRepositoryPort repository, NotificationValidator validator,
                                      NotificationMapper mapper, Clock clock) {
        return new NotificationService(repository, validator, mapper, clock);
    }

    @Bean
    TelegramClient telegramClient(NotificationsProperties props) {
        String token = props.telegramBotToken();
        if (token == null || !token.matches("[0-9]{1,20}:[A-Za-z0-9_-]{20,}")) {
            throw new IllegalArgumentException("Valid TELEGRAM_BOT_TOKEN required");
        }
        OkHttpClient http = new OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .followRedirects(false).followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .build();
        return new OkHttpTelegramClient(http, token);
    }

    @Bean
    TelegramNotificationPort telegramNotificationPort(TelegramClient client, NotificationKeyboardFactory keyboard) {
        return new TelegramNotificationAdapter(client, keyboard);
    }

    @Bean
    OrdersPort ordersPort(NotificationsProperties props) {
        String token = props.outgoingOrdersToken();
        checkToken(token, "ORDERS_NOTIFICATIONS_TOKEN");
        checkToken(props.incomingOrdersToken(), "NOTIFICATIONS_ORDERS_TOKEN");
        if (token.equals(props.incomingOrdersToken())) {
            throw new IllegalArgumentException("Use different incoming and outgoing service tokens");
        }
        URI base = URI.create(props.ordersBaseUrl());
        if (!("http".equals(base.getScheme()) || "https".equals(base.getScheme()))
                || base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null
                || base.getFragment() != null || !(base.getPath().isEmpty() || "/".equals(base.getPath()))) {
            throw new IllegalArgumentException("ORDERS_BASE_URL must be an HTTP(S) origin");
        }
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(4));
        return new OrdersClientAdapter(RestClient.builder().baseUrl(base.toString())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .requestFactory(factory).build());
    }

    @Bean
    NotificationDeliveryApi notificationDeliveryApi(NotificationRepositoryPort repository,
            TelegramNotificationPort telegram, NotificationMessageFactory messages,
            Clock clock, NotificationsProperties props) {
        if (props.pollDelayMs() < 1000) throw new IllegalArgumentException("poll-delay-ms must be >= 1000");
        return new NotificationDeliveryService(repository, telegram, messages, clock,
                props.maxAttempts(), props.leaseDuration());
    }

    @Bean
    NotificationWorker notificationWorker(NotificationDeliveryApi delivery) {
        return new NotificationWorker(delivery);
    }

    @Bean
    OrderCallbackApi orderCallbackApi(NotificationRepositoryPort repository, OrdersPort orders) {
        return new OrderCallbackService(repository, orders);
    }

    @Bean
    TelegramCallbackHandler telegramCallbackHandler(OrderCallbackApi callbacks, TelegramClient client) {
        return new TelegramCallbackHandler(callbacks, client);
    }

    @Bean
    NotificationsBot notificationsBot(NotificationsProperties props, TelegramCallbackHandler callbacks, TelegramClient client) {
        return new NotificationsBot(props.telegramBotToken(), callbacks, client);
    }

    @Bean
    FilterRegistrationBean<InternalRequestFilter> internalRequestFilter(NotificationsProperties props) {
        var bean = new FilterRegistrationBean<InternalRequestFilter>();
        bean.setFilter(new InternalRequestFilter(props.incomingOrdersToken()));
        bean.addUrlPatterns("/internal/*");
        bean.setOrder(1);
        return bean;
    }

    private static void checkToken(String token, String name) {
        if (token == null || token.length() < 32 || token.startsWith("REPLACE_")
                || token.codePoints().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException(name + " must contain at least 32 characters without whitespace");
        }
    }
}
