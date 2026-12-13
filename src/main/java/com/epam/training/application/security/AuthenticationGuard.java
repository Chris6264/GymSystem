package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.domain.model.UserRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuthenticationGuard {

    private final AuthenticationUseCase authenticationUseCase;

    public AuthenticationGuard(AuthenticationUseCase authenticationUseCase) {
        this.authenticationUseCase = authenticationUseCase;
    }

    public AuthenticatedUser requireUser(AuthenticationRequest request) {
        if (request == null) throw new AuthenticationException("Invalid credentials");

        return authenticationUseCase.authenticate(request.username(), request.password());
    }

    public AuthenticatedUser requireTrainer(AuthenticationRequest request) {
        return requireRole(request, UserRole.TRAINER);
    }

    public AuthenticatedUser requireTrainee(AuthenticationRequest request) {
        return requireRole(request, UserRole.TRAINEE);
    }

    private AuthenticatedUser requireRole(AuthenticationRequest request, UserRole requiredRole) {
        AuthenticatedUser user = requireUser(request);

        if (user.role() != requiredRole) {
            log.warn("Authorization denied. Required role: {}", requiredRole);

            throw new AuthorizationException(requiredRole + " permissions required");
        }

        return user;
    }
}