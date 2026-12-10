package com.epam.training.application.port.out;

import com.epam.training.application.dto.TraineeSummary;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TraineeDao {
    Trainee create(Trainee trainee);

    Trainee update(Trainee trainee);

    void delete(Long id);

    Optional<Trainee> select(Long id);

    Optional<Trainee> selectByUsername(String username);

    boolean existsByUsername(String username);

    List<Trainer> updateTrainers(String traineeUsername, Set<String> trainerUsernames);

    List<TraineeSummary> findAssignedByTrainerUsername(String trainerUsername);
}