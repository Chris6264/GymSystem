package com.epam.training.application.service;

import com.epam.training.application.port.out.RevokedTokenDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevokedTokenCleanupServiceTest {

    @Mock
    private RevokedTokenDao revokedTokenDao;

    private final Clock clock = Clock.fixed(
            Instant.parse("2030-01-01T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void shouldDeleteExpiredTokensRespectingRetentionBuffer() {
        var service = new RevokedTokenCleanupService(
                revokedTokenDao, clock, Duration.ofMinutes(1));

        Instant threshold = Instant.parse("2030-01-01T11:59:00Z");

        when(revokedTokenDao.deleteExpiredBefore(threshold)).thenReturn(5);

        assertEquals(5, service.cleanupExpiredTokens());

        verify(revokedTokenDao).deleteExpiredBefore(threshold);
    }

    @Test
    void shouldReturnZeroWhenNoExpiredTokensExist() {
        var service = new RevokedTokenCleanupService(
                revokedTokenDao, clock, Duration.ofMinutes(1));

        assertEquals(0, service.cleanupExpiredTokens());
    }

    @Test
    void shouldRejectNegativeRetentionBuffer() {
        assertThrows(IllegalArgumentException.class,
                () -> new RevokedTokenCleanupService(
                        revokedTokenDao, clock, Duration.ofSeconds(-1)));

        verifyNoInteractions(revokedTokenDao);
    }
}