package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.domain.model.UserRole;
import org.springframework.stereotype.Component;

@Component
public class AuthenticationGuard {
    public AuthenticatedUser requireUser(AuthenticatedUser user) {
        requireIdentity(user);

        if (!user.active()) throw new AuthenticationException("Invalid credentials");

        return user;
    }

    public AuthenticatedUser requireTrainer(AuthenticatedUser user) {
        return requireRole(requireUser(user), UserRole.TRAINER);
    }

    public AuthenticatedUser requireTrainee(AuthenticatedUser user) {
        return requireRole(requireUser(user), UserRole.TRAINEE);
    }

    public AuthenticatedUser requireTrainer(AuthenticatedUser user, String username) {
        return requireOwnership(requireTrainer(user), username);
    }

    public AuthenticatedUser requireTrainee(AuthenticatedUser user, String username) {
        return requireOwnership(requireTrainee(user), username);
    }

    public AuthenticatedUser requireTrainerForReactivation(AuthenticatedUser user, String username) {
        return requireReactivation(user, username, UserRole.TRAINER);
    }

    public AuthenticatedUser requireTraineeForReactivation(AuthenticatedUser user, String username) {
        return requireReactivation(user, username, UserRole.TRAINEE);
    }

    private AuthenticatedUser requireReactivation(AuthenticatedUser user, String username, UserRole requiredRole) {
        return requireOwnership(requireRole(requireIdentity(user), requiredRole), username);
    }

    private AuthenticatedUser requireIdentity(AuthenticatedUser user) {
        if (user == null) throw new AuthenticationException("Authentication required");

        return user;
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