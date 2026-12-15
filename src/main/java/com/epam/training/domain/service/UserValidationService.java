package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.User;

public class UserValidationService {

    public static void validateUser(User user) {
        if (user == null) throw new ValidationException("User cannot be null");

        if (user.getFirstName() == null || user.getFirstName().isBlank()) throw new ValidationException("First name cannot be empty");

        if (user.getLastName() == null || user.getLastName().isBlank()) throw new ValidationException("Last name cannot be empty");
    }
}