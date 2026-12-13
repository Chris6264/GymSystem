package com.epam.training.infrastructure.web.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
public class BasicCredentialsResolver {
    private static final String BASIC_PREFIX = "Basic ";

    public AuthenticationRequest resolve(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, BASIC_PREFIX, 0, BASIC_PREFIX.length())) {
            throw new AuthenticationException("Basic authentication required");
        }

        String encoded = authorization.substring(BASIC_PREFIX.length()).strip();
        String decoded;

        try {
            decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            throw new AuthenticationException("Invalid authentication credentials");
        }

        int separator = decoded.indexOf(':');

        if (separator <= 0 || separator == decoded.length() - 1) {
            throw new AuthenticationException("Invalid authentication credentials");
        }

        String username = decoded.substring(0, separator);
        String password = decoded.substring(separator + 1);

        return new AuthenticationRequest(username, password);
    }
}