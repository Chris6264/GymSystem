package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainee;
import java.time.LocalDate;

public class TraineeValidationService {

    public static void validateForCreation(Trainee trainee) {
        validateTrainee(trainee);

        if (trainee.getTraineeId() != null || trainee.getUserId() != null) {
            throw new ValidationException("New trainee cannot contain generated IDs");
        }
    }

    public static void validateForUpdate(Trainee trainee) {
        validateTrainee(trainee);

        IdValidationService.validateId(trainee.getTraineeId(), "Trainee ID");
    }

    private static void validateTrainee(Trainee trainee) {
        UserValidationService.validateUser(trainee);

        LocalDate dateOfBirth = trainee.getDateOfBirth();

        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth cannot be in the future");
        }

        if (trainee.getAddress() != null && trainee.getAddress().isBlank()) {
            throw new ValidationException("Address cannot be blank");
        }
    }
}