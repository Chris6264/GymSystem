package com.epam.training.domain.service;

import com.epam.training.domain.model.Trainer;

public class TrainerValidationService {
    public static void validateTrainer(Trainer trainer) {
        UserValidationService.validateUser(trainer);

        IdValidationService.validateId(trainer.getTrainerId(), "Trainer ID");

        TrainingTypeValidationService.validateTrainingType(trainer.getSpecialization());
    }
}