package com.epam.training.domain.service;

public class IdValidationService {
    public static void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new IllegalArgumentException(fieldName + " must be a positive number");
        }
}