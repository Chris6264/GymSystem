package com.epam.training.domain.model;

import java.time.Instant;

public record LoginAttempt(Long userId, int failedAttempts, Instant lockedUntil) {

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }
}