package com.epam.training.application.dto;

public record RegistrationResult(String username, String initialPassword, AccessToken accessToken) {
    @Override
    public String toString() {
        return "RegistrationResult[username=" + username + ", initialPassword=REDACTED, accessToken=REDACTED]";
    }
}