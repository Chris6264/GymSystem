package com.epam.training.application.port.in;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.domain.model.Trainee;
import java.util.Optional;

public interface TraineeUseCase {
    ProfileCreationResult create(Trainee trainee);
    Trainee update(Trainee trainee);
    void delete(Long id);
    Optional<Trainee> select(Long id);
}