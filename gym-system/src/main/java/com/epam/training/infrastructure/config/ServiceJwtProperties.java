package com.epam.training.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "gym.security.service-jwt")
public record ServiceJwtProperties(String issuer, String audience, Duration accessTokenTtl) {

    public ServiceJwtProperties {
        if (issuer == null || issuer.isBlank()) throw new IllegalArgumentException("Service JWT issuer is required");

        if (audience == null || audience.isBlank()) throw new IllegalArgumentException("Service JWT audience is required");

        if (accessTokenTtl == null || accessTokenTtl.compareTo(Duration.ofSeconds(1)) < 0 || accessTokenTtl.compareTo(Duration.ofMinutes(5)) > 0 || accessTokenTtl.getNano() != 0)
            throw new IllegalArgumentException("Service JWT duration must be between 1 and 300 whole seconds");
    }
}