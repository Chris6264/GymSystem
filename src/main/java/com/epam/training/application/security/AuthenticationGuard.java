package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.domain.model.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthenticationGuard {

    private final AuthenticationUseCase authenticationUseCase;

    public AuthenticatedUser requireUser(AuthenticationRequest request) {
        if (request == null) throw new AuthenticationException("Authentication required");
        return authenticationUseCase.authenticate(request.username(), request.password());
    }

    public AuthenticatedUser requireTrainer(AuthenticationRequest request) {
        return requireRole(request, UserRole.TRAINER);
    }

    public AuthenticatedUser requireTrainee(AuthenticationRequest request) {
        return requireRole(request, UserRole.TRAINEE);
    }

    public AuthenticatedUser requireTrainer(AuthenticationRequest request, String username) {
        return requireOwnership(requireTrainer(request), username);
    }

    public AuthenticatedUser requireTrainee(AuthenticationRequest request, String username) {
        return requireOwnership(requireTrainee(request), username);
    }

    private AuthenticatedUser requireRole(AuthenticationRequest request, UserRole requiredRole) {
        AuthenticatedUser user = requireUser(request);
        if (user.role() != requiredRole) throw new AuthorizationException(requiredRole + " permissions required");
        return user;
    }

    private AuthenticatedUser requireOwnership(AuthenticatedUser user, String username) {
        if (!user.username().equals(username)) throw new AuthorizationException("Access to this profile is not allowed");
        return user;
    }
}