package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;

public record TrainerDetails(String username, String firstName, String lastName, boolean active) {
    public TrainerDetails {
        if (username == null || username.isBlank()) throw new ValidationException("Trainer username is required");

        if (firstName == null || firstName.isBlank()) throw new ValidationException("Trainer first name is required");

        if (lastName == null || lastName.isBlank()) throw new ValidationException("Trainer last name is required");
    }
}