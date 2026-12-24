package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.in.ReactivationUseCase;
import com.epam.training.application.port.out.ReactivationAuthenticator;
import com.epam.training.application.port.out.UserDao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReactivationService implements ReactivationUseCase {

    private final ReactivationAuthenticator reactivationAuthenticator;
    private final UserDao userDao;

    @Override
    public void reactivate(String username, String password) {
        AuthenticatedUser user = reactivationAuthenticator.authenticateForReactivation(username, password);

        if (!userDao.reactivateIfCurrent(user.userId(), user.tokenVersion()))
            throw new ConflictException("Profile is already active or unavailable");

        log.debug("User reactivated successfully. User ID: {}", user.userId());
    }
}