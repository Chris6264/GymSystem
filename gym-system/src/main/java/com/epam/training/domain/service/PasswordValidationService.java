package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
import java.nio.charset.StandardCharsets;

public class PasswordValidationService {

    private static final int MIN_PASSWORD_LENGTH = 10;
    private static final int MAX_PASSWORD_BYTES = 72;

    public static void validatePassword(String password) {

        if (password == null || password.isBlank()) {
            throw new ValidationException("Password cannot be null or blank");
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must contain at least 10 characters");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ValidationException("Password cannot exceed 72 bytes");
        }
    }

    public static void validatePasswordChange(String currentPassword, String newPassword) {
        validatePassword(newPassword);

        if (newPassword.equals(currentPassword)) {
            throw new ValidationException("New password must be different from current password");
        }
    }
}