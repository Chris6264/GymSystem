package com.epam.training.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "gym.security.jwt")
public record JwtProperties(String issuer, String audience, Duration accessTokenTtl, String secret) {
    public JwtProperties {
        if (issuer == null || issuer.isBlank()) throw new IllegalArgumentException("JWT issuer is required");

        if (audience == null || audience.isBlank()) throw new IllegalArgumentException("JWT audience is required");

        if (accessTokenTtl == null || accessTokenTtl.getSeconds() < 1) throw new IllegalArgumentException("JWT access token duration must be positive");

        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("JWT secret is required");
    }

    @Override
    public String toString() {
        return "JwtProperties[issuer=" + issuer + ", audience=" + audience + ", accessTokenTtl=" + accessTokenTtl + ", secret=REDACTED]";
    }
}