package com.epam.training.application.service;

import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.User;
import com.epam.training.domain.service.UserCredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserCredentialsService {

    private UserDao userDao;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = userDao;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public String generateCredentials(User user) {

        log.debug("Credentials generation requested");

        String rawPassword = UserCredentialsGenerator.generatePassword();

        user.setUserName(generateUniqueUserName(user));

        user.setPassword(passwordEncoder.encode(rawPassword));

        log.debug("Credentials generated successfully");

        return rawPassword;
    }

    private String generateUniqueUserName(User user) {

        String baseUserName = UserCredentialsGenerator.generateUserName(user.getFirstName(), user.getLastName());

        String userName = baseUserName;
        int counter = 1;

        while (userDao.existsByUsername(userName)) {
            userName = baseUserName + counter;
            counter++;
        }

        log.debug("Unique username generated. User ID: {}, collisions: {}", user.getUserId(), counter - 1);

        return userName;
    }

    public void preserveCredentials(User existing, User updated) {

        updated.setUserName(existing.getUserName());
        updated.setPassword(existing.getPassword());

        log.debug("Existing user credentials preserved. User ID: {}", existing.getUserId());
    }
}