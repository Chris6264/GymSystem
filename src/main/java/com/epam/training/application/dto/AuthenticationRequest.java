package com.epam.training.application.dto;

public record AuthenticationRequest( String username, String password) {
    @Override
    public String toString() {
        return "AuthenticationRequest[username=" + username + "]";
    }
}