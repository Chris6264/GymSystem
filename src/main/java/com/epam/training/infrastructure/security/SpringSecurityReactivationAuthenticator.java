package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.ReactivationAuthenticator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class SpringSecurityReactivationAuthenticator implements ReactivationAuthenticator {

    private final AuthenticationManager authenticationManager;

    public SpringSecurityReactivationAuthenticator(@Qualifier("statusAuthenticationManager") AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Override
    public AuthenticatedUser authenticateForReactivation(String username, String password) {
        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        } catch (AuthenticationServiceException exception) {
            throw exception;
        } catch (org.springframework.security.core.AuthenticationException exception) {
            throw new AuthenticationException("Invalid credentials");
        }

        if (!authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof GymPrincipal principal))
            throw new IllegalStateException("Unexpected authentication result");

        return principal.getAuthenticatedUser();
    }
}