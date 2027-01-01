package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainer;

public class TrainerValidationService {

    public static void validateForCreation(Trainer trainer) {
        validateTrainer(trainer);

        if (trainer.getTrainerId() != null || trainer.getUserId() != null) {
            throw new ValidationException("New trainer cannot contain generated IDs");
        }
    }

    public static void validateForUpdate(Trainer trainer) {
        validateTrainer(trainer);

        IdValidationService.validateId(trainer.getTrainerId(), "Trainer ID");
    }

    private static void validateTrainer(Trainer trainer) {
        UserValidationService.validateUser(trainer);

        TrainingTypeValidationService.validateTrainingType(trainer.getSpecialization());
    }
}