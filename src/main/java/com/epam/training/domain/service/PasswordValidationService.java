package com.epam.training.domain.service;

import java.nio.charset.StandardCharsets;

public class PasswordValidationService {

    private static final int MIN_PASSWORD_LENGTH = 10;
    private static final int MAX_PASSWORD_BYTES = 72;

    public static void validatePassword(String password) {

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be null or blank");
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must contain at least 10 characters");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("Password cannot exceed 72 bytes");
        }
    }

    public static void validatePasswordChange(String currentPassword, String newPassword) {
        validatePassword(newPassword);

        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("New password must be different from current password");
        }
    }
}