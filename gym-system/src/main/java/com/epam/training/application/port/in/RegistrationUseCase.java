package com.epam.training.application.port.in;

import com.epam.training.application.dto.RegistrationResult;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;

public interface RegistrationUseCase {
    RegistrationResult registerTrainee(Trainee trainee);

    RegistrationResult registerTrainer(Trainer trainer);
}