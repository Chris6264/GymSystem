package com.epam.training.application.service;

import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.User;
import com.epam.training.domain.service.UserCredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Objects;
import java.util.function.Predicate;

@Slf4j
@Service
public class UserCredentialsService {

    private UserDao userDao;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setUserDao(UserDao userDao) { this.userDao = userDao; }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public String generateCredentials(User user) {

        log.debug("Credentials generation requested");

        String rawPassword = UserCredentialsGenerator.generatePassword();

        user.setUserName(generateUniqueUserName(user, userDao::existsByUsername));

        user.setPassword(passwordEncoder.encode(rawPassword));

        log.debug("Credentials generated successfully");

        return rawPassword;
    }

    private String generateUniqueUserName(User user, Predicate<String> usernameExists) {
        String baseUserName = UserCredentialsGenerator.generateUserName(user.getFirstName(), user.getLastName());

        String userName = baseUserName;
        int counter = 1;

        while (usernameExists.test(userName)) {

            userName = baseUserName + counter;
            counter++;
        }

        log.debug("Unique username generated. User ID: {}, collisions: {}", user.getUserId(), counter - 1);

        return userName;
    }

    public void updateCredentials(User existing, User updated) {
        boolean nameChanged = !Objects.equals(existing.getFirstName(), updated.getFirstName()) || !Objects.equals(existing.getLastName(), updated.getLastName());

        if (nameChanged) updated.setUserName(generateUniqueUserName(updated, username -> userDao.existsByUsernameAndUserIdNot(username, existing.getUserId())));
        else updated.setUserName(existing.getUserName());

        updated.setPassword(existing.getPassword());

        log.debug("User credentials processed. User ID: {}, name changed: {}", existing.getUserId(), nameChanged);
    }

    private boolean hasNameChanged(User existingUser, User updatedUser) {
        return !Objects.equals(existingUser.getFirstName(), updatedUser.getFirstName())
                || !Objects.equals(existingUser.getLastName(), updatedUser.getLastName());
    }
}