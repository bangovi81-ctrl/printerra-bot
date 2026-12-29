package config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Set;

@ConfigurationProperties(prefix="app.registration")
public record RegistrationProperties(Set<Long> allowedUserIds,Long executorUserId,Set<Long> adminUserIds,
                                     Set<Long> executorUserIds,String accessFile) {}
