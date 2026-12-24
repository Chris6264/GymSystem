package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymJwtAuthenticationConverterTest {

    private static final String USERNAME = "John.Smith";
    private static final String TOKEN_ID = "test-token-id";
    private static final Long USER_ID = 1L;
    private static final long TOKEN_VERSION = 2L;

    @Mock
    private GymUserDetailsService userDetailsService;

    @Mock
    private LoginAttemptUseCase loginAttemptUseCase;

    @Mock
    private RevokedTokenDao revokedTokenDao;

    @InjectMocks
    private GymJwtAuthenticationConverter converter;

    private GymPrincipal principal(boolean active) {
        var user = new AuthenticatedUser(
                USER_ID, USERNAME, UserRole.TRAINEE, active, TOKEN_VERSION);

        return new GymPrincipal(user, "encoded-password", active);
    }

    private Jwt jwtWithClaim(String claim, Object value) {
        Instant now = Instant.now();

        Map<String, Object> claims = new HashMap<>(Map.of(
                "jti", TOKEN_ID,
                "sub", USER_ID.toString(),
                "username", USERNAME,
                "role", UserRole.TRAINEE.name(),
                "ver", TOKEN_VERSION,
                "token_use", "access"
        ));

        if (value == null) claims.remove(claim);
        else claims.put(claim, value);

        return new Jwt(
                "test-token",
                now,
                now.plusSeconds(900),
                Map.of("alg", "HS256"),
                claims
        );
    }

    private Jwt validJwt() {
        return jwtWithClaim("ver", TOKEN_VERSION);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectMissingOrBlankUsername(String username) {
        Jwt jwt = jwtWithClaim("username", username);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt));

        verifyNoInteractions(userDetailsService, loginAttemptUseCase);
    }

    @Test
    void shouldRejectTokenForUnknownUser() {
        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenThrow(new UsernameNotFoundException("User not found"));

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(validJwt()));

        verifyNoInteractions(loginAttemptUseCase);
    }

    @Test
    void shouldRejectTokenForInactiveUser() {
        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal(false));

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(validJwt()));

        verifyNoInteractions(loginAttemptUseCase);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "sub, 999",
            "sub, NULL",
            "role, TRAINER",
            "role, NULL"
    }, nullValues = "NULL")
    void shouldRejectTokenWithIncorrectIdentityOrRole(String claim, String value) {
        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal(true));

        Jwt jwt = jwtWithClaim(claim, value);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt));

        verifyNoInteractions(loginAttemptUseCase);
    }

    private static Stream<Arguments> invalidVersions() {
        return Stream.of(
                Arguments.of((Object) null),
                Arguments.of("2"),
                Arguments.of(2.5),
                Arguments.of(-1L),
                Arguments.of(1L)
        );
    }

    @ParameterizedTest
    @MethodSource("invalidVersions")
    void shouldRejectInvalidOrOutdatedTokenVersion(Object version) {
        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal(true));

        Jwt jwt = jwtWithClaim("ver", version);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwt));

        verifyNoInteractions(loginAttemptUseCase);
    }

    @Test
    void shouldRejectTokenWhenAccountIsLocked() {
        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal(true));

        when(loginAttemptUseCase.isLocked(USER_ID)).thenReturn(true);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(validJwt()));

        verify(loginAttemptUseCase).isLocked(USER_ID);
    }

    @Test
    void shouldAcceptIntegerTokenVersion() {
        var principal = principal(true);

        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal);

        Jwt jwt = jwtWithClaim("ver", 2);

        var authentication = converter.convert(jwt);

        assertInstanceOf(JwtAuthenticationToken.class, authentication);
        assertTrue(authentication.isAuthenticated());
        assertSame(principal, authentication.getPrincipal());
        assertNull(principal.getPassword());
    }

    @Test
    void shouldAcceptLongTokenVersion() {
        var principal = principal(true);

        when(userDetailsService.loadUserByUsername(USERNAME))
                .thenReturn(principal);

        var authentication = converter.convert(validJwt());

        assertInstanceOf(JwtAuthenticationToken.class, authentication);
        assertTrue(authentication.isAuthenticated());
        assertSame(principal, authentication.getPrincipal());
        assertNull(principal.getPassword());
    }
}