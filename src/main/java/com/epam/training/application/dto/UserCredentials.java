package com.epam.training.application.dto;

public record UserCredentials( Long userId, String userName, String password, boolean active)
{
    @Override
    public String toString() {
        return "UserCredentials[userId=" + userId
              + ", userName=" + userName
                + ", active=" + active + "]";
    }
}