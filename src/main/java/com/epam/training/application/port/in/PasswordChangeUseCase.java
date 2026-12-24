package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticatedUser;

public interface PasswordChangeUseCase {
    void changePassword(AuthenticatedUser user, String currentPassword, String newPassword);
}