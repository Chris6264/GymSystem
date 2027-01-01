package com.epam.training.application.port.in;

public interface RevokedTokenCleanupUseCase {
    int cleanupExpiredTokens();
}