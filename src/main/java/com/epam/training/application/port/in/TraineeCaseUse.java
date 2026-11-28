package com.epam.training.application.port.in;

import com.epam.training.domain.model.Trainee;

import java.util.Optional;

public interface TraineeCaseUse {
    Trainee create(Trainee trainee);
    Trainee update(Trainee trainee);
    void delete(Long id);
    Optional<Trainee> select(Long id);
}
