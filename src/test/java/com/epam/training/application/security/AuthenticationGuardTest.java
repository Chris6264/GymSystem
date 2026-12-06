package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;

import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.application.security.AuthenticationGuard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;


import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyString;

@ExtendWith(MockitoExtension.class)
class AuthenticationGuardTest {
    @Mock AuthenticationUseCase authenticationUseCase;
    @InjectMocks AuthenticationGuard guard;
    private final AuthenticationRequest request=new AuthenticationRequest("John.Smith","Password12");
    @Test void trainerAccepted() { when(authenticationUseCase.authenticateTrainer(request.username(),request.password())).thenReturn(true); assertDoesNotThrow(()->guard.requireTrainer(request)); }
    @Test void traineeAccepted() { when(authenticationUseCase.authenticateTrainee(request.username(),request.password())).thenReturn(true); assertDoesNotThrow(()->guard.requireTrainee(request)); }
    @Test void trainerRejected() { assertThrows(AuthenticationException.class,()->guard.requireTrainer(request)); }
    @Test void traineeRejected() { assertThrows(AuthenticationException.class,()->guard.requireTrainee(request)); }
    @Test void nullRejectedWithoutAuthentication() { assertThrows(AuthenticationException.class,()->guard.requireTrainer(null)); assertThrows(AuthenticationException.class,()->guard.requireTrainee(null)); assertThrows(AuthenticationException.class,()->guard.requireUser(null)); verifyNoInteractions(authenticationUseCase); }
    @Test void anyRoleAcceptsTrainer() { when(authenticationUseCase.authenticateTrainer(request.username(),request.password())).thenReturn(true); assertDoesNotThrow(()->guard.requireUser(request)); verify(authenticationUseCase,never()).authenticateTrainee(anyString(),anyString()); }
    @Test void anyRoleAcceptsTrainee() { when(authenticationUseCase.authenticateTrainee(request.username(),request.password())).thenReturn(true); assertDoesNotThrow(()->guard.requireUser(request)); }
    @Test void anyRoleRejectsInvalidCredentials() { assertThrows(AuthenticationException.class,()->guard.requireUser(request)); }

}
