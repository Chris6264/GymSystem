package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.domain.model.Trainer;
import java.util.Optional;

public interface TrainerUseCase {
    ProfileCreationResult<Trainer> create(Trainer trainer);
    Trainer update(AuthenticationRequest request, TrainerProfileUpdate profile);
    Optional<Trainer> select(AuthenticationRequest request);
    void activate(AuthenticationRequest request);
    void deactivate(AuthenticationRequest request);
}
