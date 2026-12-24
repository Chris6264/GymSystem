package com.epam.training.application.service;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.port.in.LoginUseCase;
import com.epam.training.application.port.out.AccessTokenIssuer;
import com.epam.training.application.port.out.UserAuthenticator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginService implements LoginUseCase {

    private final UserAuthenticator userAuthenticator;
    private final AccessTokenIssuer accessTokenIssuer;

    @Override
    public AccessToken login(String username, String password) {
        log.debug("User login requested");

        AuthenticatedUser user = userAuthenticator.authenticate(username, password);

        AccessToken token = accessTokenIssuer.issue(user);

        log.debug("Access token issued. User ID: {}", user.userId());

        return token;
    }
}