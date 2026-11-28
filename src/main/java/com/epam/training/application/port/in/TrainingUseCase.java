package com.epam.training.application.port.in;

import com.epam.training.domain.model.Training;

import java.util.Optional;

public interface TrainingUseCase {
    Training create(Training training);
    Optional<Training> select(Long id);
}
