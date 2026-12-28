package com.dtf.bot.printerra.orders.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="app.orders")
public record OrdersProperties(String registrationBaseUrl,String registrationToken,
        String notificationsBaseUrl,String notificationsToken,String incomingNotificationsToken,
        String jwtPublicKeyPath,String jwtIssuer,String jwtAudience,String storageRoot,
        long maxFileSizeBytes,long maxTotalBytes,int maxFiles,long outboxDelayMs) {
    @Override public String toString(){return "OrdersProperties[REDACTED]";}
}
