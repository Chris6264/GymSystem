package com.epam.training.domain.service;

import com.epam.training.domain.model.TrainingType;

import java.util.Objects;

public class TrainingTypeValidationService {

    public static void validateTrainingType(TrainingType type) {
        Objects.requireNonNull(type,"Training type cannot be null");

        IdValidationService.validateId(type.getTrainingTypeId(), "Training Type ID");

        if (type.getTrainingTypeName() == null || type.getTrainingTypeName().isBlank()) {
            throw new IllegalArgumentException("Training type name cannot be empty");
         }
    }
}