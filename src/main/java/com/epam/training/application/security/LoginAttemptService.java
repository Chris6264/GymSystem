package com.epam.training.application.security;

import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.application.port.out.LoginAttemptDao;
import com.epam.training.domain.model.LoginAttempt;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@AllArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class LoginAttemptService implements LoginAttemptUseCase {

    private final LoginAttemptDao loginAttemptDao;
    private final Clock clock;
    private final int maxAttempts;
    private final Duration lockDuration;

    @Override
    public Optional<Long> lockUserByUsername(String username) {
        return loginAttemptDao.lockUserByUsername(username);
    }

    @Override
    public boolean isLocked(Long userId) {
        Instant now = clock.instant();

        return loginAttemptDao.findByUserId(userId)
                .map(attempt -> attempt.isLocked(now))
                .orElse(false);
    }

    @Override
    public void recordFailure(Long userId) {
        Instant now = clock.instant();

        LoginAttempt current = loginAttemptDao.findByUserId(userId).orElseGet(() -> new LoginAttempt(userId, 0, null));

        if (current.isLocked(now)) return;

        int previousAttempts = current.lockedUntil() == null ? current.failedAttempts() : 0;
        int failedAttempts = Math.min(previousAttempts, maxAttempts - 1) + 1;

        Instant lockedUntil = failedAttempts >= maxAttempts ? now.plus(lockDuration) : null;

        loginAttemptDao.save(new LoginAttempt(userId, failedAttempts, lockedUntil));

        if (lockedUntil != null) log.warn("Account temporarily locked. User ID: {}, Locked until: {}", userId, lockedUntil);
        else log.debug("Failed login recorded. User ID: {}, Attempts: {}", userId, failedAttempts);
    }

    @Override
    public void recordSuccess(Long userId) {
        loginAttemptDao.deleteByUserId(userId);

        log.debug("Login attempts cleared. User ID: {}", userId);
    }
}
