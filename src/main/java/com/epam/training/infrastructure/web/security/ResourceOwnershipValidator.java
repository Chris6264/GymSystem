package com.epam.training.infrastructure.web.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthorizationException;
import org.springframework.stereotype.Component;

@Component
public class ResourceOwnershipValidator {

    public void validate(AuthenticationRequest request, String username) {
        if (!username.equals(request.username())) throw new AuthorizationException("Access to this profile is not allowed");
    }
}