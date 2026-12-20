package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticatedUser;

public interface AuthenticationUseCase {
    AuthenticatedUser authenticate(String username, String password);

    void changePassword(String username, String currentPassword, String newPassword);

    boolean authenticateTrainer(String username, String password);

    boolean authenticateTrainee(String username, String password);

    void changeTrainerPassword(String username, String currentPassword, String newPassword);

    void changeTraineePassword(String username, String currentPassword, String newPassword);

    AuthenticatedUser authenticateForReactivation(String username, String password);
}
