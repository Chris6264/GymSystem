package com.epam.training.application.port.out;

import com.epam.training.domain.model.Training;
import java.util.Optional;

public interface TrainingDao {
    Training create(Training training);
    Optional<Training> select(Long id);
    void deleteByTraineeId(Long traineeId);
}