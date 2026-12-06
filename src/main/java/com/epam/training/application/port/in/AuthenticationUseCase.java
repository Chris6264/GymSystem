package com.epam.training.application.port.in;

public interface AuthenticationUseCase {
    boolean authenticateTrainer(String username, String password);

    boolean authenticateTrainee(String username, String password);

    void changeTrainerPassword(String username, String currentPassword, String newPassword);

    void changeTraineePassword(String username, String currentPassword, String newPassword);
}
