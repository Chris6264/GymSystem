package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;

public class IdValidationService {

    public static void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new ValidationException(fieldName + " must be a positive number");
    }
}