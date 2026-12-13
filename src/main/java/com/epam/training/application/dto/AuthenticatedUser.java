package com.epam.training.application.dto;

import com.epam.training.domain.model.UserRole;

public record AuthenticatedUser(Long userId, String username, UserRole role, boolean active) { }