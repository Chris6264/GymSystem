package com.epam.training.application.service;

import com.epam.training.application.port.in.RevokedTokenCleanupUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class RevokedTokenCleanupService implements RevokedTokenCleanupUseCase {

    private final RevokedTokenDao revokedTokenDao;
    private final Clock clock;
    private final Duration retentionBuffer;

    public RevokedTokenCleanupService(RevokedTokenDao revokedTokenDao, Clock clock, Duration retentionBuffer) {
        this.revokedTokenDao = Objects.requireNonNull(revokedTokenDao);
        this.clock = Objects.requireNonNull(clock);
        this.retentionBuffer = Objects.requireNonNull(retentionBuffer);

        if (retentionBuffer.isNegative()) throw new IllegalArgumentException("Retention buffer cannot be negative");
    }

    @Override
    public int cleanupExpiredTokens() {
        Instant threshold = clock.instant().minus(retentionBuffer);

        return revokedTokenDao.deleteExpiredBefore(threshold);
    }
}
