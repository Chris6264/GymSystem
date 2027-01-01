package com.epam.training.application.port.out;

import com.epam.training.application.dto.AuthenticatedUser;

public interface ReactivationAuthenticator {
    AuthenticatedUser authenticateForReactivation(String username, String password);
}