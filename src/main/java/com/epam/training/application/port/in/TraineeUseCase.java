package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.domain.model.Trainee;
import java.util.Optional;

public interface TraineeUseCase {
    ProfileCreationResult<Trainee> create(Trainee trainee);
    Trainee update(  AuthenticationRequest request, TraineeProfileUpdate profile);
    void delete(Long id);
    Optional<Trainee> select(AuthenticationRequest request);
    void activate(AuthenticationRequest request);
    void deactivate(AuthenticationRequest request);
    void delete(AuthenticationRequest request);
}