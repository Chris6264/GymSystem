package com.epam.training.infrastructure.scheduling;

import com.epam.training.application.port.in.RevokedTokenCleanupUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "gym.security.jwt.revocation-cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class RevokedTokenCleanupScheduler {

    private final RevokedTokenCleanupUseCase cleanupUseCase;

    @Scheduled(fixedDelayString = "${gym.security.jwt.revocation-cleanup-interval:600000}", initialDelayString = "${gym.security.jwt.revocation-cleanup-interval:600000}")
    public void cleanup() {
        int deleted = cleanupUseCase.cleanupExpiredTokens();

        if (deleted > 0) log.debug("Expired revoked tokens removed. Count: {}", deleted);
    }
}