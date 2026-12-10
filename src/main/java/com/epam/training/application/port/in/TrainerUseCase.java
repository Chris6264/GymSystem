package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.domain.model.Trainer;
import java.util.Optional;

public interface TrainerUseCase {
    ProfileCreationResult<Trainer> create(Trainer trainer);

    TrainerProfile update(AuthenticationRequest request, TrainerProfileUpdate profile);

    Optional<TrainerProfile> select(AuthenticationRequest request);

    void activate(AuthenticationRequest request);

    void deactivate(AuthenticationRequest request);
}
