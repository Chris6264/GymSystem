package com.epam.training.application.dto;

import com.epam.training.domain.model.User;

public record ProfileCreationResult<T extends User>(T profile, String initialPassword) {
    @Override
    public String toString() {
        return "ProfileCreationResult[profile=" + profile + "]";
    }
}