package com.epam.training.application.service;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.User;
import com.epam.training.domain.service.UserCredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Objects;

@Slf4j
@Service
public class UserCredentialsService {

    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    public void generateCredentials(User user) {
        log.debug("Credentials generation requested. User ID: {}", user.getUserId());

        user.setUserName(generateUniqueUserName(user));
        user.setPassword(UserCredentialsGenerator.generatePassword());

        log.debug("Credentials generated successfully. User ID: {}", user.getUserId());
    }

    private String generateUniqueUserName(User user) {
        String baseUserName = UserCredentialsGenerator.generateUserName(user.getFirstName(), user.getLastName());

        String userName = baseUserName;
        int counter = 1;

        while (trainerDao.existsByUsername(userName) || traineeDao.existsByUsername(userName)) {
            userName = baseUserName + counter;
            counter++;
        }

        log.debug("Unique username generated. User ID: {}, collisions: {}", user.getUserId(), counter - 1);

        return userName;
    }

    public void updateCredentials(User existingUser, User updatedUser) {

        log.debug("Credentials update requested. User ID: {}", existingUser.getUserId());

        if (hasNameChanged(existingUser, updatedUser)) {
            log.debug("Name changed. Regenerating username. User ID: {}", existingUser.getUserId());
            updatedUser.setUserName(generateUniqueUserName(updatedUser));
        } else {
            updatedUser.setUserName(existingUser.getUserName());
            log.debug("Name unchanged. Username preserved. User ID: {}", existingUser.getUserId());
        }

        updatedUser.setPassword(existingUser.getPassword());

        log.debug("Credentials update completed. User ID: {}", existingUser.getUserId());
    }

    private boolean hasNameChanged(User existingUser, User updatedUser) {
        return !Objects.equals(existingUser.getFirstName(), updatedUser.getFirstName())
                || !Objects.equals(existingUser.getLastName(), updatedUser.getLastName());
    }
}