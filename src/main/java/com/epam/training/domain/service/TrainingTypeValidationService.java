package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.TrainingType;

public class TrainingTypeValidationService {

    public static void validateTrainingType(TrainingType type) {
        if (type == null) throw new ValidationException("Training type cannot be null");

        IdValidationService.validateId(type.getTrainingTypeId(), "Training Type ID");
    }
}