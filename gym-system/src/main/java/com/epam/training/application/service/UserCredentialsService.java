package com.epam.training.application.service;

import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.User;
import com.epam.training.domain.service.UserCredentialsGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserCredentialsService {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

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
}