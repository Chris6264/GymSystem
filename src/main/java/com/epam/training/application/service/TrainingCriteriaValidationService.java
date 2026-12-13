package com.epam.training.application.service;

import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.service.IdValidationService;
import java.time.LocalDate;

public class TrainingCriteriaValidationService {

    public static void validate(TraineeTrainingCriteria criteria) {

        if (criteria == null) throw new ValidationException("Trainee training criteria cannot be null");

        validateDateRange(criteria.fromDate(), criteria.toDate());

        validateOptionalName(criteria.trainerName(), "Trainer name");

        if (criteria.trainingTypeId() != null) IdValidationService.validateId(criteria.trainingTypeId(), "Training type ID");
    }

    public static void validate(TrainerTrainingCriteria criteria) {
        if (criteria == null) throw new ValidationException("Trainer training criteria cannot be null");

        validateDateRange(criteria.fromDate(), criteria.toDate());

        validateOptionalName(criteria.traineeName(), "Trainee name");
    }

    private static void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ValidationException("From date cannot be after to date");
        }
    }

    private static void validateOptionalName(String name, String fieldName) {
        if (name != null && name.isBlank()) throw new ValidationException(fieldName + " cannot be blank");
    }
}