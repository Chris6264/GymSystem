package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.in.PasswordChangeUseCase;
import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.UserAuthenticator;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.service.PasswordValidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class PasswordChangeService implements PasswordChangeUseCase {

    private final UserDao userDao;
    private final UserAuthenticator userAuthenticator;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void changePassword(AuthenticatedUser user, String currentPassword, String newPassword) {
        if (user == null || !user.active())
            throw new AuthenticationException("Invalid credentials");

        UserCredentials stored = userDao.selectByUsername(user.username())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        if (!Objects.equals(user.userId(), stored.userId())
                || !stored.active() || user.tokenVersion() != stored.tokenVersion())
            throw new AuthenticationException("Invalid credentials");

        AuthenticatedUser verified = userAuthenticator.authenticate(user.username(), currentPassword);

        if (!Objects.equals(user.userId(), verified.userId())
                || user.role() != verified.role()
                || !verified.active()
                || verified.tokenVersion() != stored.tokenVersion())
            throw new AuthenticationException("Invalid credentials");

        PasswordValidationService.validatePasswordChange(currentPassword, newPassword);

        String encodedPassword = passwordEncoder.encode(newPassword);

        if (!userDao.updatePasswordIfCurrent(
                user.userId(), stored.tokenVersion(), stored.password(), encodedPassword))
            throw new ConflictException("Password could not be changed because the user state has changed");

        log.debug("Password change processed. User ID: {}", user.userId());
    }
}