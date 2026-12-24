package com.epam.training.application.port.in;

import com.epam.training.application.dto.AccessToken;

public interface LoginUseCase {
    AccessToken login(String username, String password);
}