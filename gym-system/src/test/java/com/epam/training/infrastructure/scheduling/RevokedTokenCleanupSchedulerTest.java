package com.epam.training.infrastructure.scheduling;

import com.epam.training.application.port.in.RevokedTokenCleanupUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevokedTokenCleanupSchedulerTest {

    @Mock
    private RevokedTokenCleanupUseCase cleanupUseCase;

    @InjectMocks
    private RevokedTokenCleanupScheduler scheduler;

    @Test
    void shouldDelegateCleanupWhenExpiredTokensExist() {
        when(cleanupUseCase.cleanupExpiredTokens()).thenReturn(5);

        scheduler.cleanup();

        verify(cleanupUseCase).cleanupExpiredTokens();
        verifyNoMoreInteractions(cleanupUseCase);
    }

    @Test
    void shouldCompleteNormallyWhenNoExpiredTokensExist() {
        when(cleanupUseCase.cleanupExpiredTokens()).thenReturn(0);

        assertDoesNotThrow(scheduler::cleanup);

        verify(cleanupUseCase).cleanupExpiredTokens();
        verifyNoMoreInteractions(cleanupUseCase);
    }

    @Test
    void shouldPropagateCleanupFailure() {
        var failure = new IllegalStateException("Database unavailable");

        when(cleanupUseCase.cleanupExpiredTokens()).thenThrow(failure);

        assertSame(failure, assertThrows(IllegalStateException.class, scheduler::cleanup));

        verify(cleanupUseCase).cleanupExpiredTokens();
    }
}