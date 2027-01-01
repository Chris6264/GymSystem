package com.epam.training.application.dto;

public record AccessToken(String token, long expiresIn) {
    @Override
    public String toString() {
        return "AccessToken[token=REDACTED, expiresIn=" + expiresIn + "]";
    }
}