package com.dtf.bot.printerra.notifications.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "app.notifications")
public record NotificationsProperties(
        String telegramBotToken,
        String incomingOrdersToken,
        String ordersBaseUrl,
        String outgoingOrdersToken,
        int maxAttempts,
        Duration leaseDuration,
        long pollDelayMs
) {
    @Override
    public String toString() {
        return "NotificationsProperties[REDACTED]";
    }
}
