package com.epam.training.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "gym.security.login")
public record LoginAttemptProperties(int maxAttempts, Duration lockDuration) {
    public LoginAttemptProperties {
        if (maxAttempts < 1) throw new IllegalArgumentException("Maximum login attempts must be greater than zero");

        if (lockDuration == null || lockDuration.isNegative() || lockDuration.isZero()) throw new IllegalArgumentException("Login lock duration must be positive");
    }
}