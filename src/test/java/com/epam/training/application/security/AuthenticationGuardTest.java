package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationGuardTest {

    @Mock AuthenticationUseCase authenticationUseCase;
    @InjectMocks AuthenticationGuard guard;

    private final AuthenticationRequest request = new AuthenticationRequest("Test.User", "TestPass123");

    private AuthenticatedUser authenticateAs(UserRole role, boolean active) {
        var user = new AuthenticatedUser(1L, request.username(), role, active);
        when(authenticationUseCase.authenticate(request.username(), request.password())).thenReturn(user);
        return user;
    }

    private AuthenticatedUser authenticateForReactivationAs(UserRole role, boolean active) {
        var user = new AuthenticatedUser(1L, request.username(), role, active);
        when(authenticationUseCase.authenticateForReactivation(request.username(), request.password())).thenReturn(user);
        return user;
    }

    @Test
    void acceptsTrainerAndAuthenticatesOnlyOnce() {
        assertSame(authenticateAs(UserRole.TRAINER, true), guard.requireTrainer(request, request.username()));

        verify(authenticationUseCase).authenticate(request.username(), request.password());
        verifyNoMoreInteractions(authenticationUseCase);
    }

    @Test
    void acceptsInactiveTraineeForReactivation() {
        var user = authenticateForReactivationAs(UserRole.TRAINEE, false);

        assertSame(user, guard.requireTraineeForReactivation(request, request.username()));
        assertFalse(user.active());

        verify(authenticationUseCase).authenticateForReactivation(request.username(), request.password());
        verifyNoMoreInteractions(authenticationUseCase);
    }

    @Test
    void acceptsInactiveTrainerForReactivation() {
        var user = authenticateForReactivationAs(UserRole.TRAINER, false);

        assertSame(user, guard.requireTrainerForReactivation(request, request.username()));
        assertFalse(user.active());

        verify(authenticationUseCase).authenticateForReactivation(request.username(), request.password());
        verifyNoMoreInteractions(authenticationUseCase);
    }

    @Test
    void acceptsActiveTrainerForReactivation() {
        var user = authenticateForReactivationAs(UserRole.TRAINER, true);

        assertSame(user, guard.requireTrainerForReactivation(request, request.username()));
    }

    @Test
    void acceptsActiveTraineeForReactivation() {
        var user = authenticateForReactivationAs(UserRole.TRAINEE, true);

        assertSame(user, guard.requireTraineeForReactivation(request, request.username()));
    }

    @Test
    void genericGuardAcceptsTrainer() {
        assertSame(authenticateAs(UserRole.TRAINER, true), guard.requireUser(request));
    }

    @Test
    void genericGuardAcceptsTrainee() {
        assertSame(authenticateAs(UserRole.TRAINEE, true), guard.requireUser(request));
    }

    @Test
    void genericGuardRejectsInactiveUser() {
        when(authenticationUseCase.authenticate(request.username(), request.password()))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> guard.requireUser(request));
    }

    @Test
    void inactiveTraineeCannotAccessRegularOperations() {
        when(authenticationUseCase.authenticate(request.username(), request.password()))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(request, request.username()));

        verify(authenticationUseCase, never()).authenticateForReactivation(anyString(), anyString());
    }

    @Test
    void inactiveTrainerCannotAccessRegularOperations() {
        when(authenticationUseCase.authenticate(request.username(), request.password()))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(request, request.username()));

        verify(authenticationUseCase, never()).authenticateForReactivation(anyString(), anyString());
    }

    @Test
    void rejectsTrainerAccessForTrainee() {
        authenticateAs(UserRole.TRAINEE, true);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainer(request));
    }

    @Test
    void rejectsTraineeAccessForTrainer() {
        authenticateAs(UserRole.TRAINER, true);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainee(request));
    }

    @Test
    void trainerCannotAccessAnotherProfile() {
        authenticateAs(UserRole.TRAINER, true);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainer(request, "Other.User"));
    }

    @Test
    void traineeCannotAccessAnotherProfile() {
        authenticateAs(UserRole.TRAINEE, true);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainee(request, "Other.User"));
    }

    @Test
    void trainerCannotReactivateAnotherProfile() {
        authenticateForReactivationAs(UserRole.TRAINER, false);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainerForReactivation(request, "Other.User"));
    }

    @Test
    void traineeCannotReactivateAnotherProfile() {
        authenticateForReactivationAs(UserRole.TRAINEE, false);

        assertThrows(AuthorizationException.class, () -> guard.requireTraineeForReactivation(request, "Other.User"));
    }

    @Test
    void traineeCannotReactivateAsTrainer() {
        authenticateForReactivationAs(UserRole.TRAINEE, false);

        assertThrows(AuthorizationException.class, () -> guard.requireTrainerForReactivation(request, request.username()));
    }

    @Test
    void trainerCannotReactivateAsTrainee() {
        authenticateForReactivationAs(UserRole.TRAINER, false);

        assertThrows(AuthorizationException.class, () -> guard.requireTraineeForReactivation(request, request.username()));
    }

    @Test
    void badCredentialsFailBeforeOwnershipCheck() {
        when(authenticationUseCase.authenticate(request.username(), request.password()))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(request, "Other.User"));
    }

    @Test
    void reactivationRejectsInvalidCredentials() {
        when(authenticationUseCase.authenticateForReactivation(request.username(), request.password()))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> guard.requireTrainerForReactivation(request, request.username()));
        assertThrows(AuthenticationException.class, () -> guard.requireTraineeForReactivation(request, request.username()));
    }

    @Test
    void nullCredentialsRejectedBeforeLookup() {
        assertThrows(AuthenticationException.class, () -> guard.requireUser(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(null));

        verifyNoInteractions(authenticationUseCase);
    }

    @Test
    void reactivationRejectsNullCredentialsBeforeLookup() {
        assertThrows(AuthenticationException.class, () -> guard.requireTrainerForReactivation(null, request.username()));
        assertThrows(AuthenticationException.class, () -> guard.requireTraineeForReactivation(null, request.username()));

        verifyNoInteractions(authenticationUseCase);
    }
}