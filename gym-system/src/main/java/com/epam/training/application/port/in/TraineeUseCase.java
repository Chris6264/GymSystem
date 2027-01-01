package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfile;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import java.util.List;
import java.util.Optional;

public interface TraineeUseCase {
    ProfileCreationResult<Trainee> create(Trainee trainee);

    Optional<TraineeProfile> select(AuthenticatedUser user, String username);

    TraineeProfile update(AuthenticatedUser user, String username, TraineeProfileUpdate profile);

    void delete(AuthenticatedUser user, String username);

    void activate(AuthenticatedUser user, String username);

    void deactivate(AuthenticatedUser user, String username);

    List<Trainer> getUnassignedTrainers(AuthenticatedUser user, String username);

    List<Trainer> updateTrainers(AuthenticatedUser user, String username, TrainerAssignmentRequest assignment);
}