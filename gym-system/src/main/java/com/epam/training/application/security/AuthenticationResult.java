package com.epam.training.application.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

public record AuthenticationResult(Authentication authentication, AuthenticationException failure) {}