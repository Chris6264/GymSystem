package com.epam.training.domain.service;

import com.epam.training.domain.model.Training;
import java.time.Duration;
import java.util.Objects;

public class TrainingValidationService {
    public static void validateForCreation(Training training) {

        Objects.requireNonNull(training, "Training cannot be null");

        if (training.getTrainingId() != null) {
            throw new IllegalArgumentException("New training cannot contain a generated ID");
        }

        IdValidationService.validateId(training.getTraineeId(), "Trainee ID");

        IdValidationService.validateId(training.getTrainerId(), "Trainer ID");

        if (training.getTrainingName() == null || training.getTrainingName().isBlank()) {
            throw new IllegalArgumentException("Training name cannot be empty");
        }

        TrainingTypeValidationService.validateTrainingType(training.getTrainingType());

        if (training.getTrainingDate() == null) {
            throw new IllegalArgumentException("Training date cannot be null");
        }

        validateDuration(training.getTrainingDuration());
    }

    private static void validateDuration(Duration duration) {

        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("Training duration must be positive");
        }

        if (duration.getNano() != 0) {
            throw new IllegalArgumentException("Training duration must use whole seconds");
        }
    }
}