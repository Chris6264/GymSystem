package com.epam.training.application.dto;

public record UserCredentials(Long userId, String userName, String password, boolean active, long tokenVersion) {

    public UserCredentials(Long userId, String userName, String password, boolean active) {
        this(userId, userName, password, active, 0L);
    }

    @Override
    public String toString() {
        return "UserCredentials[userId=" + userId
                + ", userName=" + userName
                + ", active=" + active
                + ", tokenVersion=" + tokenVersion + "]";
    }
}