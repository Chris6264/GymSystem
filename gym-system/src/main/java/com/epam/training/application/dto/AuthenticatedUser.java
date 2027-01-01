package com.epam.training.application.dto;

import com.epam.training.domain.model.UserRole;

public record AuthenticatedUser(Long userId, String username, UserRole role, boolean active, long tokenVersion) {
    public AuthenticatedUser(Long userId, String username, UserRole role, boolean active) {
        this(userId, username, role, active, 0L);
    }
}