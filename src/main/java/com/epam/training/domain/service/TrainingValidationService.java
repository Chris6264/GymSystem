package com.epam.training.domain.service;

import com.epam.training.domain.model.Training;

import java.util.Objects;

public class TrainingValidationService {
    public static void validateTraining(Training training) {
        Objects.requireNonNull(training,"Training cannot be null");

        TraineeValidationService.validateTraineeId(training.getTraineeId());
        TrainerValidationService.validateTrainerId(training.getTrainerId());

        if (training.getTrainingName() == null || training.getTrainingName().isBlank()) {
            throw new IllegalArgumentException("Training name cannot be empty");
        }

        if (training.getTrainingType() == null) throw new IllegalArgumentException("Training type cannot be null");

        if (training.getTrainingDate() == null) throw new IllegalArgumentException("Training date cannot be null");

        if (training.getTrainingDuration() == null
                || training.getTrainingDuration().isZero()
                || training.getTrainingDuration().isNegative()) {
            throw new IllegalArgumentException("Training duration must be positive");
        }
    }
}