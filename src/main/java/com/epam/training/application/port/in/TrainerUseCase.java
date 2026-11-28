package com.epam.training.application.port.in;

import com.epam.training.domain.model.Trainer;

import java.util.Optional;

public interface TrainerUseCase {
    Trainer create(Trainer trainer);
    Trainer update(Trainer trainer);
    Optional<Trainer> select(Long id);
}
