package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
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

    Optional<TraineeProfile> select(AuthenticationRequest request, String username);

    TraineeProfile update(AuthenticationRequest request, String username, TraineeProfileUpdate profile);

    void delete(AuthenticationRequest request, String username);

    void activate(AuthenticationRequest request, String username);

    void deactivate(AuthenticationRequest request, String username);

    List<Trainer> getUnassignedTrainers(AuthenticationRequest request, String username);

    List<Trainer> updateTrainers(AuthenticationRequest request, String username, TrainerAssignmentRequest assignment);
}