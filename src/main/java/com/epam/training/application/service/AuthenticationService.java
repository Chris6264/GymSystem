package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.UserRole;
import com.epam.training.domain.service.PasswordValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@Transactional(readOnly = true)
public class AuthenticationService implements AuthenticationUseCase {

    private UserDao userDao;
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setUserDao(UserDao userDao) { this.userDao = userDao; }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) { this.trainerDao = trainerDao; }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) { this.traineeDao = traineeDao; }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) { this.passwordEncoder = passwordEncoder; }

    @Override
    public AuthenticatedUser authenticate(String username, String password) {
        UserCredentials user = verifyCredentials(username, password);

        UserRole role = resolveRole(user.userName());

        log.debug("User authentication completed. User ID: {}, role: {}", user.userId(), role);

        return new AuthenticatedUser(user.userId(), user.userName(), role, user.active());
    }

    @Override
    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        AuthenticatedUser user = authenticate(username, currentPassword);

        updatePassword(user.userId(), currentPassword, newPassword);
    }

    @Override
    public boolean authenticateTrainer(String username, String password) {
        return authenticateWithRole(username, password, UserRole.TRAINER);
    }

    @Override
    public boolean authenticateTrainee(String username, String password) {
        return authenticateWithRole(username, password, UserRole.TRAINEE);
    }

    @Override
    @Transactional
    public void changeTrainerPassword(String username, String currentPassword, String newPassword) {
        changePasswordWithRole(username, currentPassword, newPassword, UserRole.TRAINER);
    }

    @Override
    @Transactional
    public void changeTraineePassword(String username, String currentPassword, String newPassword) {
        changePasswordWithRole(username, currentPassword, newPassword, UserRole.TRAINEE);
    }

    private UserCredentials verifyCredentials(String username, String password) {
        if (!isValidInput(username, password)) throw new AuthenticationException("Invalid credentials");

        return userDao.selectByUsername(username)
                .filter(user -> passwordEncoder.matches(password, user.password()))
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));
    }

    private UserRole resolveRole(String username) {
        boolean trainer = trainerDao.existsByUsername(username);
        boolean trainee = traineeDao.existsByUsername(username);

        if (trainer && !trainee) return UserRole.TRAINER;

        if (trainee && !trainer) return UserRole.TRAINEE;

        throw new IllegalStateException("User must have exactly one role");
    }

    private boolean authenticateWithRole(
            String username,
            String password,
            UserRole requiredRole) {

        try {
            AuthenticatedUser user = authenticate(
                    username,
                    password
            );

            return user.role() == requiredRole;

        } catch (AuthenticationException exception) {
            return false;
        }
    }

    private void changePasswordWithRole(
            String username,
            String currentPassword,
            String newPassword,
            UserRole requiredRole) {

        AuthenticatedUser user = authenticate(
                username,
                currentPassword
        );

        if (user.role() != requiredRole) {
            throw new AuthorizationException(
                    requiredRole + " permissions required"
            );
        }

        updatePassword(
                user.userId(),
                currentPassword,
                newPassword
        );
    }

    private void updatePassword(
            Long userId,
            String currentPassword,
            String newPassword) {

        PasswordValidationService.validatePasswordChange(
                currentPassword,
                newPassword
        );

        String encodedPassword =
                passwordEncoder.encode(newPassword);

        userDao.updatePassword(userId, encodedPassword);

        log.debug(
                "Password change processed. User ID: {}",
                userId
        );
    }

    private boolean isValidInput(
            String username,
            String password) {

        return username != null
                && !username.isBlank()
                && password != null
                && !password.isBlank()
                && password.getBytes(
                StandardCharsets.UTF_8
        ).length <= 72;
    }
}