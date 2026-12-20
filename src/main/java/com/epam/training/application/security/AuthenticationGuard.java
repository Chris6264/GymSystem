package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.domain.model.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationGuard {

    private final AuthenticationUseCase authenticationUseCase;

    public AuthenticatedUser requireUser(AuthenticationRequest request) {
        if (request == null) throw new AuthenticationException("Authentication required");
        return authenticationUseCase.authenticate(request.username(), request.password());
    }

    public AuthenticatedUser requireTrainer(AuthenticationRequest request) {
        return requireRole(requireUser(request), UserRole.TRAINER);
    }

    public AuthenticatedUser requireTrainee(AuthenticationRequest request) {
        return requireRole(requireUser(request), UserRole.TRAINEE);
    }

    public AuthenticatedUser requireTrainer(AuthenticationRequest request, String username) {
        return requireOwnership(requireTrainer(request), username);
    }

    public AuthenticatedUser requireTrainee(AuthenticationRequest request, String username) {
        return requireOwnership(requireTrainee(request), username);
    }

    public AuthenticatedUser requireTrainerForReactivation(AuthenticationRequest request, String username) {
        return requireReactivation(request, username, UserRole.TRAINER);
    }

    public AuthenticatedUser requireTraineeForReactivation(AuthenticationRequest request, String username) {
        return requireReactivation(request, username, UserRole.TRAINEE);
    }

    private AuthenticatedUser requireReactivation(AuthenticationRequest request, String username, UserRole requiredRole) {
        if (request == null) throw new AuthenticationException("Authentication required");

        AuthenticatedUser user = authenticationUseCase.authenticateForReactivation(request.username(), request.password());

        return requireOwnership(requireRole(user, requiredRole), username);
    }

    private AuthenticatedUser requireRole(AuthenticatedUser user, UserRole requiredRole) {
        if (user.role() != requiredRole) throw new AuthorizationException(requiredRole + " permissions required");
        return user;
    }

    private AuthenticatedUser requireOwnership(AuthenticatedUser user, String username) {
        if (!user.username().equals(username)) throw new AuthorizationException("Access to this profile is not allowed");
        return user;
    }
}