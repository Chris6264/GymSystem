package com.epam.training.domain.service;

import com.epam.training.domain.model.Training;

import java.util.Objects;

public class TrainingValidationService {
    public static void validateTraining(Training training) {
        Objects.requireNonNull(training,"Training cannot be null");

        IdValidationService.validateId(training.getTrainingId(), "Training ID");

        IdValidationService.validateId(training.getTraineeId(), "Trainee ID");

        IdValidationService.validateId(training.getTrainerId(), "Trainer ID");

        if (training.getTrainingName() == null || training.getTrainingName().isBlank()) {
            throw new IllegalArgumentException("Training name cannot be empty");
        }

        TrainingTypeValidationService.validateTrainingType(training.getTrainingType());

        if (training.getTrainingDate() == null) {
            throw new IllegalArgumentException("Training date cannot be null");
        }

        if (training.getTrainingDuration() == null
                || training.getTrainingDuration().isZero()
                || training.getTrainingDuration().isNegative()) {
            throw new IllegalArgumentException(
                    "Training duration must be positive"
            );
        }
    }
}