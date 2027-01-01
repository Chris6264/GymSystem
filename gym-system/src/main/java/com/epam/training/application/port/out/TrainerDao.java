package com.epam.training.application.port.out;

import com.epam.training.application.dto.TrainerSummary;
import com.epam.training.domain.model.Trainer;
import java.util.List;
import java.util.Optional;

public interface TrainerDao {
    Trainer create(Trainer trainer);

    Trainer update(Trainer trainer);

    Optional<Trainer> select(Long id);

    Optional<Trainer> selectByUsername(String username);

    boolean existsByUsername(String username);

    List<Trainer> findActiveUnassignedByTraineeUsername(String traineeUsername);

    List<TrainerSummary> findAssignedByTraineeUsername(String traineeUsername);
}
