package com.epam.training.application.port.out;

public interface RegistrationMetrics {
    void recordTrainerRegistration();

    void recordTraineeRegistration();
}
