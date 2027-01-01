package com.epam.training.application.port.in;

import java.time.Instant;

public interface LogoutUseCase {
    void logout(String tokenId, Instant expiresAt);
}