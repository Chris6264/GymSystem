package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.domain.model.Trainer;
import java.util.Optional;

public interface TrainerUseCase {
    ProfileCreationResult<Trainer> create(Trainer trainer);

    Optional<TrainerProfile> select(AuthenticationRequest request, String username);

    TrainerProfile update(AuthenticationRequest request, String username, TrainerProfileUpdate profile);

    void activate(AuthenticationRequest request, String username);

    void deactivate(AuthenticationRequest request, String username);
}