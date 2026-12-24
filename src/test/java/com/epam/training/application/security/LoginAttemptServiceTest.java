package com.epam.training.application.security;

import com.epam.training.application.port.out.LoginAttemptDao;
import com.epam.training.domain.model.LoginAttempt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private LoginAttemptDao loginAttemptDao;

    @Mock
    private Clock clock;

    private LoginAttemptService service;

    private static final Long USER_ID = 1L;
    private static final Instant NOW = Instant.parse("2026-12-23T23:00:00Z");
    private static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    @BeforeEach
    void setUp() {
        service = new LoginAttemptService(loginAttemptDao, clock, 3, LOCK_DURATION);
    }

    @Test
    void shouldLockExistingUser() {
        when(loginAttemptDao.lockUserByUsername("Test.User")).thenReturn(Optional.of(USER_ID));

        assertEquals(USER_ID, service.lockUserByUsername("Test.User").orElseThrow());
    }

    @Test
    void shouldReturnEmptyForUnknownUser() {
        when(loginAttemptDao.lockUserByUsername("Unknown.User")).thenReturn(Optional.empty());

        assertTrue(service.lockUserByUsername("Unknown.User").isEmpty());
    }

    @Test
    void shouldNotBeLockedWhenNoAttemptsExist() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertFalse(service.isLocked(USER_ID));
    }

    @Test
    void shouldNotBeLockedBeforeMaximumAttempts() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.of(new LoginAttempt(USER_ID, 2, null)));

        assertFalse(service.isLocked(USER_ID));
    }

    @Test
    void shouldBeLockedBeforeExpiration() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW.plus(LOCK_DURATION))));

        assertTrue(service.isLocked(USER_ID));
    }

    @Test
    void shouldNotBeLockedAfterExpiration() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW.minusSeconds(1))));

        assertFalse(service.isLocked(USER_ID));
    }

    @Test
    void shouldNotBeLockedAtExactExpiration() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW)));

        assertFalse(service.isLocked(USER_ID));
    }

    @Test
    void shouldRecordFirstFailedAttempt() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.empty());

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 1, null));
    }

    @Test
    void shouldRecordSecondFailedAttempt() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.of(new LoginAttempt(USER_ID, 1, null)));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 2, null));
    }

    @Test
    void shouldLockAccountAfterThirdFailedAttempt() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.of(new LoginAttempt(USER_ID, 2, null)));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 3, NOW.plus(LOCK_DURATION)));
    }

    @Test
    void shouldNotExtendExistingLock() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW.plusSeconds(60))));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao, never()).save(any());
    }

    @Test
    void shouldRestartCounterAfterLockExpiration() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW.minusSeconds(1))));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 1, null));
    }

    @Test
    void shouldRestartCounterAtExactExpiration() {
        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID))
                .thenReturn(Optional.of(new LoginAttempt(USER_ID, 3, NOW)));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 1, null));
    }

    @Test
    void shouldClearAttemptsAfterSuccessfulLogin() {
        service.recordSuccess(USER_ID);

        verify(loginAttemptDao).deleteByUserId(USER_ID);
    }

    @Test
    void shouldRespectConfiguredMaximumAttempts() {
        service = new LoginAttemptService(loginAttemptDao, clock, 2, LOCK_DURATION);

        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.of(new LoginAttempt(USER_ID, 1, null)));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 2, NOW.plus(LOCK_DURATION)));
    }

    @Test
    void shouldRespectConfiguredLockDuration() {
        Duration customDuration = Duration.ofMinutes(10);

        service = new LoginAttemptService(loginAttemptDao, clock, 3, customDuration);

        when(clock.instant()).thenReturn(NOW);
        when(loginAttemptDao.findByUserId(USER_ID)).thenReturn(Optional.of(new LoginAttempt(USER_ID, 2, null)));

        service.recordFailure(USER_ID);

        verify(loginAttemptDao).save(new LoginAttempt(USER_ID, 3, NOW.plus(customDuration)));
    }
}