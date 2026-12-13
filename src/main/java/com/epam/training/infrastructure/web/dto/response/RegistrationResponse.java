package com.epam.training.infrastructure.web.dto.response;

public record RegistrationResponse(String username, String password) {
    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username + ", password=REDACTED]";
    }
}