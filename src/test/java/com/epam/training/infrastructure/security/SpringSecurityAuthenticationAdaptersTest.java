package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpringSecurityAuthenticationAdaptersTest {

    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "TestPassword123!";

    @Mock
    private AuthenticationManager authenticationManager;

    private enum AdapterType {
        LOGIN,
        REACTIVATION
    }

    private BiFunction<String, String, AuthenticatedUser> adapter(AdapterType type) {
        return switch (type) {
            case LOGIN -> new SpringSecurityUserAuthenticator(
                    authenticationManager)::authenticate;

            case REACTIVATION -> new SpringSecurityReactivationAuthenticator(
                    authenticationManager)::authenticateForReactivation;
        };
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldReturnAuthenticatedUser(AdapterType type) {
        boolean active = type == AdapterType.LOGIN;

        var expected = new AuthenticatedUser(
                1L, USERNAME, UserRole.TRAINEE, active, 2L);

        var principal = new GymPrincipal(expected, "encoded-password", true);

        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);

        var result = adapter(type).apply(USERNAME, PASSWORD);

        assertSame(expected, result);

        var captor = ArgumentCaptor.forClass(Authentication.class);

        verify(authenticationManager).authenticate(captor.capture());

        var submitted = captor.getValue();

        assertFalse(submitted.isAuthenticated());
        assertEquals(USERNAME, submitted.getName());
        assertEquals(PASSWORD, submitted.getCredentials());
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldTranslateBadCredentialsException(AdapterType type) {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Incorrect password"));

        var exception = assertThrows(AuthenticationException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD));

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldTranslateLockedAccountException(AdapterType type) {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new LockedException("Account temporarily locked"));

        var exception = assertThrows(AuthenticationException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD));

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldTranslateDisabledAccountException(AdapterType type) {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new DisabledException("Inactive account"));

        var exception = assertThrows(AuthenticationException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD));

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldPropagateAuthenticationServiceException(AdapterType type) {
        var failure = new AuthenticationServiceException("Service unavailable");

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(failure);

        assertSame(failure, assertThrows(AuthenticationServiceException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD)));
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldRejectUnauthenticatedResult(AdapterType type) {
        var authentication = UsernamePasswordAuthenticationToken.unauthenticated(
                USERNAME, PASSWORD);

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);

        var exception = assertThrows(IllegalStateException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD));

        assertEquals("Unexpected authentication result", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(AdapterType.class)
    void shouldRejectUnexpectedPrincipalType(AdapterType type) {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                USERNAME, null, List.of());

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authentication);

        var exception = assertThrows(IllegalStateException.class,
                () -> adapter(type).apply(USERNAME, PASSWORD));

        assertEquals("Unexpected authentication result", exception.getMessage());
    }
}