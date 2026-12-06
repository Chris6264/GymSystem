package com.epam.training.application.service;

import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.domain.service.PasswordValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Predicate;

@Slf4j
@Service
@Transactional(readOnly = true)
public class AuthenticationService implements AuthenticationUseCase {

    private UserDao userDao;
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = userDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public boolean authenticateTrainer(String username, String password) {
        boolean authenticated = authenticate(username, password,trainerDao::existsByUsername).isPresent();

        log.debug("Trainer authentication completed. Success: {}", authenticated);

        return authenticated;
    }

    @Override
    public boolean authenticateTrainee(String username, String password) {

        boolean authenticated = authenticate(username, password,traineeDao::existsByUsername).isPresent();

        log.debug("Trainee authentication completed. Success: {}", authenticated);

        return authenticated;
    }

    @Override
    @Transactional
    public void changeTrainerPassword(String username, String currentPassword, String newPassword) {
        changePassword(username,currentPassword,newPassword,trainerDao::existsByUsername);
    }

    @Override
    @Transactional
    public void changeTraineePassword(String username, String currentPassword, String newPassword) {
        changePassword(username,currentPassword,newPassword,traineeDao::existsByUsername);
    }

    private Optional<UserCredentials> authenticate(String username, String password, Predicate<String> profileExists) {
        if (!isValidInput(username, password)) return Optional.empty();

        return userDao.selectByUsername(username)
                .filter(user -> passwordEncoder.matches(password, user.password()))
                .filter(user -> profileExists.test(username));
    }

    private void changePassword(String username, String currentPassword, String newPassword, Predicate<String> profileExists) {

        UserCredentials user = authenticate(username, currentPassword, profileExists)
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        PasswordValidationService.validatePasswordChange(currentPassword, newPassword);

        String encodedPassword = passwordEncoder.encode(newPassword);

        userDao.updatePassword(user.userId(), encodedPassword);

        log.debug("Password change processed. User ID: {}", user.userId());
    }

    private boolean isValidInput(String username, String password) {
        return username != null
                && !username.isBlank()
                && password != null
                && !password.isBlank()
                && password.getBytes(
                StandardCharsets.UTF_8).length <= 72;
    }
}