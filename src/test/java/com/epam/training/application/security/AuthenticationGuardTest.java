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
    @Test void acceptsTrainerAndAuthenticatesOnlyOnce() {
        assertSame(authenticateAs(UserRole.TRAINER, true), guard.requireTrainer(request, request.username()));
        verify(authenticationUseCase).authenticate(request.username(), request.password()); verifyNoMoreInteractions(authenticationUseCase);
    }
    @Test void acceptsInactiveTraineeForReactivation() { assertSame(authenticateAs(UserRole.TRAINEE, false), guard.requireTrainee(request, request.username())); }
    @Test void genericGuardAcceptsTrainer() { assertSame(authenticateAs(UserRole.TRAINER, true), guard.requireUser(request)); }
    @Test void genericGuardAcceptsTrainee() { assertSame(authenticateAs(UserRole.TRAINEE, true), guard.requireUser(request)); }
    @Test void rejectsTrainerAccessForTrainee() { authenticateAs(UserRole.TRAINEE, true); assertThrows(AuthorizationException.class, () -> guard.requireTrainer(request)); }
    @Test void rejectsTraineeAccessForTrainer() { authenticateAs(UserRole.TRAINER, true); assertThrows(AuthorizationException.class, () -> guard.requireTrainee(request)); }
    @Test void trainerCannotAccessAnotherProfile() { authenticateAs(UserRole.TRAINER, true); assertThrows(AuthorizationException.class, () -> guard.requireTrainer(request, "Other.User")); }
    @Test void traineeCannotAccessAnotherProfile() { authenticateAs(UserRole.TRAINEE, true); assertThrows(AuthorizationException.class, () -> guard.requireTrainee(request, "Other.User")); }
    @Test void badCredentialsFailBeforeOwnershipCheck() {
        when(authenticationUseCase.authenticate(request.username(), request.password())).thenThrow(new AuthenticationException("Invalid credentials"));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(request, "Other.User"));
    }
    @Test void nullCredentialsRejectedBeforeLookup() {
        assertThrows(AuthenticationException.class, () -> guard.requireUser(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(null)); verifyNoInteractions(authenticationUseCase);
    }
}
