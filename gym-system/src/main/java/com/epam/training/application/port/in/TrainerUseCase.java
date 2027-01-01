package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.domain.model.Trainer;
import java.util.Optional;

public interface TrainerUseCase {
    ProfileCreationResult<Trainer> create(Trainer trainer);

    Optional<TrainerProfile> select(AuthenticatedUser user, String username);

    TrainerProfile update(AuthenticatedUser user, String username, TrainerProfileUpdate profile);

    void activate(AuthenticatedUser user, String username);

    void deactivate(AuthenticatedUser user, String username);
}