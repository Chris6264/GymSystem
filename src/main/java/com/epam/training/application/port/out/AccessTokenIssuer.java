package com.epam.training.application.port.out;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;

public interface AccessTokenIssuer {
    AccessToken issue(AuthenticatedUser user);
}