package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymJwtRevocationTest {

    @Mock
    private GymUserDetailsService userDetailsService;

    @Mock
    private LoginAttemptUseCase loginAttemptUseCase;

    @Mock
    private RevokedTokenDao revokedTokenDao;

    @InjectMocks
    private GymJwtAuthenticationConverter converter;

    private static final String USERNAME = "John.Smith";
    private static final String TOKEN_ID = "test-token-id";

    private Jwt jwt(String tokenId) {
        var builder = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("sub", "1")
                .claim("username", USERNAME)
                .claim("role", "TRAINEE")
                .claim("ver", 3L)
                .issuedAt(Instant.parse("2030-01-01T12:00:00Z"))
                .expiresAt(Instant.parse("2030-01-01T12:15:00Z"));

        if (tokenId != null) builder.claim("jti", tokenId);

        return builder.build();
    }

    @Test
    void shouldRejectRevokedToken() {
        when(revokedTokenDao.existsByTokenId(TOKEN_ID)).thenReturn(true);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt(TOKEN_ID)));

        verify(revokedTokenDao).existsByTokenId(TOKEN_ID);
        verifyNoInteractions(userDetailsService, loginAttemptUseCase);
    }

    @Test
    void shouldRejectTokenWithoutJti() {
        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt(null)));

        verifyNoInteractions(
                revokedTokenDao, userDetailsService, loginAttemptUseCase);
    }

    @Test
    void shouldRejectTokenWithBlankJti() {
        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt(" ")));

        verifyNoInteractions(
                revokedTokenDao, userDetailsService, loginAttemptUseCase);
    }

    @Test
    void shouldAuthenticateNonRevokedToken() {
        var user = new AuthenticatedUser(
                1L, USERNAME, UserRole.TRAINEE, true, 3L);

        var principal = new GymPrincipal(user, "stored-hash", true);
        var jwt = jwt(TOKEN_ID);

        when(revokedTokenDao.existsByTokenId(TOKEN_ID)).thenReturn(false);
        when(userDetailsService.loadUserByUsername(USERNAME)).thenReturn(principal);
        when(loginAttemptUseCase.isLocked(1L)).thenReturn(false);

        var result = assertInstanceOf(
                JwtAuthenticationToken.class, converter.convert(jwt));

        assertTrue(result.isAuthenticated());
        assertSame(principal, result.getPrincipal());
        assertSame(jwt, result.getToken());
        assertNull(principal.getPassword());

        verify(revokedTokenDao).existsByTokenId(TOKEN_ID);
        verify(userDetailsService).loadUserByUsername(USERNAME);
        verify(loginAttemptUseCase).isLocked(1L);
    }
}