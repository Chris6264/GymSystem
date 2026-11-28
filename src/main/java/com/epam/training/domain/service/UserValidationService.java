package com.epam.training.domain.service;

import com.epam.training.domain.model.User;
import java.util.Objects;

public class UserValidationService {
    public static void validateUser(User user){
        Objects.requireNonNull(user,"User cannot be null");

        IdValidationService.validateId(user.getUserId(), "User ID");

        if (user.getFirstName() == null || user.getFirstName().isBlank()) {
            throw new IllegalArgumentException("First name cannot be empty");
        }

        if (user.getLastName() == null || user.getLastName().isBlank()) {
            throw new IllegalArgumentException("Last name cannot be empty");
        }
    }
}