package com.epam.training.application.port.in;

import java.util.Optional;

public interface LoginAttemptUseCase {
    Optional<Long> lockUserByUsername(String username);

    boolean isLocked(Long userId);

    void recordFailure(Long userId);

    void recordSuccess(Long userId);
}