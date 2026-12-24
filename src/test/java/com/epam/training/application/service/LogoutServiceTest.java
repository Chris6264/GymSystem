package com.epam.training.application.service;

import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.RevokedTokenDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutServiceTest {

    @Mock
    private RevokedTokenDao revokedTokenDao;

    @InjectMocks
    private LogoutService service;

    private static final String TOKEN_ID = "test-token-id";
    private static final Instant EXPIRES_AT =
            Instant.parse("2030-01-01T12:15:00Z");

    @Test
    void shouldRevokeAccessToken() {
        assertDoesNotThrow(() -> service.logout(TOKEN_ID, EXPIRES_AT));

        verify(revokedTokenDao).revoke(TOKEN_ID, EXPIRES_AT);
    }

    @Test
    void shouldRejectNullTokenId() {
        assertThrows(AuthenticationException.class,
                () -> service.logout(null, EXPIRES_AT));

        verifyNoInteractions(revokedTokenDao);
    }

    @Test
    void shouldRejectBlankTokenId() {
        assertThrows(AuthenticationException.class,
                () -> service.logout(" ", EXPIRES_AT));

        verifyNoInteractions(revokedTokenDao);
    }

    @Test
    void shouldRejectMissingExpiration() {
        assertThrows(AuthenticationException.class,
                () -> service.logout(TOKEN_ID, null));

        verifyNoInteractions(revokedTokenDao);
    }
}