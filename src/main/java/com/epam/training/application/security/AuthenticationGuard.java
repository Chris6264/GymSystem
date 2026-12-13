package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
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
        validateRequest(request);

        if (!authenticateTrainer(request) && !authenticateTrainee(request)) throw invalidCredentials();
    }

    public void requireTrainer(AuthenticationRequest request) {
        validateRequest(request);

        if (authenticateTrainer(request)) return;

        if (authenticateTrainee(request)) throw insufficientPermissions("Trainer");

        throw invalidCredentials();
    }

    public void requireTrainee(AuthenticationRequest request) {
        validateRequest(request);

        if (authenticateTrainee(request)) return;


        if (authenticateTrainer(request)) throw insufficientPermissions("Trainee");


        throw invalidCredentials();
    }

    private boolean authenticateTrainer(AuthenticationRequest request){
        return authenticationUseCase.authenticateTrainer(request.username(),request.password());
    }

    private boolean authenticateTrainee(AuthenticationRequest request) {
        return authenticationUseCase.authenticateTrainee(request.username(), request.password());
    }

    private void validateRequest(AuthenticationRequest request) {
        if (request == null) throw invalidCredentials();
    }

    private AuthenticationException invalidCredentials() {
        log.warn("Authentication required or invalid credentials");

        return new AuthenticationException("Invalid credentials");
    }

    private AuthorizationException insufficientPermissions(String requiredRole) {
        log.warn("Authorization denied. Required role: {}", requiredRole);

        return new AuthorizationException(requiredRole + " permissions required");
    }
}
