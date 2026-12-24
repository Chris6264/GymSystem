package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.ReactivationAuthenticator;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReactivationServiceTest {

    @Mock
    private ReactivationAuthenticator reactivationAuthenticator;

    @Mock
    private UserDao userDao;

    @InjectMocks
    private ReactivationService service;

    private final String username = "John.Smith";
    private final String password = "Password123";

    @Test
    void shouldReactivateInactiveTrainee() {
        var user = new AuthenticatedUser(
                1L, username, UserRole.TRAINEE, false, 3L);

        when(reactivationAuthenticator.authenticateForReactivation(username, password))
                .thenReturn(user);

        when(userDao.reactivateIfCurrent(1L, 3L)).thenReturn(true);

        assertDoesNotThrow(() -> service.reactivate(username, password));

        verify(userDao).reactivateIfCurrent(1L, 3L);
    }

    @Test
    void shouldReactivateInactiveTrainer() {
        var user = new AuthenticatedUser(
                1L, username, UserRole.TRAINER, false, 3L);

        when(reactivationAuthenticator.authenticateForReactivation(username, password))
                .thenReturn(user);

        when(userDao.reactivateIfCurrent(1L, 3L)).thenReturn(true);

        assertDoesNotThrow(() -> service.reactivate(username, password));

        verify(userDao).reactivateIfCurrent(1L, 3L);
    }

    @Test
    void shouldRejectReactivationWhenAuthenticationFails() {
        when(reactivationAuthenticator.authenticateForReactivation(username, password))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class,
                () -> service.reactivate(username, password));

        verifyNoInteractions(userDao);
    }

    @Test
    void shouldRejectReactivationOfAlreadyActiveUser() {
        var user = new AuthenticatedUser(
                1L, username, UserRole.TRAINEE, true, 3L);

        when(reactivationAuthenticator.authenticateForReactivation(username, password))
                .thenReturn(user);

        when(userDao.reactivateIfCurrent(1L, 3L)).thenReturn(false);

        assertThrows(ConflictException.class,
                () -> service.reactivate(username, password));

        verify(userDao).reactivateIfCurrent(1L, 3L);
    }

    @Test
    void shouldRejectReactivationWhenTokenVersionIsStale() {
        var user = new AuthenticatedUser(
                1L, username, UserRole.TRAINEE, false, 3L);

        when(reactivationAuthenticator.authenticateForReactivation(username, password))
                .thenReturn(user);

        when(userDao.reactivateIfCurrent(1L, 3L)).thenReturn(false);

        assertThrows(ConflictException.class,
                () -> service.reactivate(username, password));

        verify(userDao).reactivateIfCurrent(1L, 3L);
    }
}