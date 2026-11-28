package com.epam.training.domain.service;

import com.epam.training.domain.model.Trainee;
import java.time.LocalDate;

public class TraineeValidationService {
    public static void validateTrainee(Trainee trainee) {
        UserValidationService.validateUser(trainee);
        LocalDate dateOfBirth = trainee.getDateOfBirth();

        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth cannot be in the future");
        }

        if (trainee.getAddress() == null || trainee.getAddress().isBlank()) {
            throw new IllegalArgumentException("Address cannot be empty");
        }
    }

    public static void validateTraineeId(Long id){
        if (id == null || id <= 0) throw new IllegalArgumentException("User ID must be a positive number");
    }
}