package com.epam.training.application.service;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.User;
import com.epam.training.domain.service.UserCredentialsGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserCredentialsService {

    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) { this.trainerDao = trainerDao; }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) { this.traineeDao = traineeDao;}

    public void generateCredentials(User user) {
        user.setUserName(generateUniqueUserName(user));
        user.setPassword(UserCredentialsGenerator.generatePassword());
    }

    private String generateUniqueUserName(User user) {

        String baseUserName = UserCredentialsGenerator.generateUserName(user.getFirstName(), user.getLastName());

        String userName = baseUserName;
        int counter = 1;

        while (trainerDao.existsByUsername(userName) || traineeDao.existsByUsername(userName)) {
            userName = baseUserName + counter;
            counter++;
        }

        return userName;
    }

    public void updateCredentials(User existingUser, User updatedUser) {

        if (hasNameChanged(existingUser, updatedUser)) updatedUser.setUserName(generateUniqueUserName(updatedUser));
        else updatedUser.setUserName(existingUser.getUserName());

        updatedUser.setPassword(existingUser.getPassword());
    }

    private boolean hasNameChanged(User existingUser, User updatedUser) {
        return !existingUser.getFirstName().equals(updatedUser.getFirstName())
                || !existingUser.getLastName().equals(updatedUser.getLastName());
    }
}