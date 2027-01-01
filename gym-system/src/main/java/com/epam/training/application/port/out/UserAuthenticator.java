package com.epam.training.application.port.out;

import com.epam.training.application.dto.AuthenticatedUser;

public interface UserAuthenticator {
    AuthenticatedUser authenticate(String username, String password);
}