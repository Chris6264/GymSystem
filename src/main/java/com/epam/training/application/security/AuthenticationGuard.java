package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuthenticationGuard {
    private final AuthenticationUseCase authenticationUseCase;

    public AuthenticationGuard(AuthenticationUseCase authenticationUseCase) {
        this.authenticationUseCase = authenticationUseCase;
    }

    public void requireUser(AuthenticationRequest request) {

        if (request == null) denyAccess();

        boolean authenticated = authenticationUseCase.authenticateTrainer(request.username(), request.password())
                        || authenticationUseCase.authenticateTrainee(request.username(), request.password());

        if (!authenticated) denyAccess();
    }

    public void requireTrainer(AuthenticationRequest request) {
        if (request == null || !authenticationUseCase.authenticateTrainer(request.username(), request.password())) {
            denyAccess();
        }
    }

    public void requireTrainee(AuthenticationRequest request) {
        if (request == null || !authenticationUseCase.authenticateTrainee(request.username(), request.password())) {
            denyAccess();
        }
    }

    private void denyAccess() {

        log.warn("Authentication required or invalid credentials");

        throw new AuthenticationException("Invalid credentials");
    }
}
