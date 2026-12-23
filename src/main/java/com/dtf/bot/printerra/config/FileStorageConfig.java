package com.dtf.bot.printerra.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

@Component
@ConfigurationProperties(prefix = "app.storage")
@Validated
@Getter
@Setter
public class FileStorageConfig {

    @NotBlank
    private String root = "storage";

    @Positive
    private long maxFileSizeBytes = 20_000_000;

    public Path getRootPath() {
        return Path.of(root)
                .toAbsolutePath()
                .normalize();
    }

    public Path getTempPath() {
        return getRootPath().resolve("temp");
    }

    public Path getOrdersPath() {
        return getRootPath().resolve("orders");
    }
}
