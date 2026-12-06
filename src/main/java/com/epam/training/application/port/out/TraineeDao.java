package com.epam.training.application.port.out;

import com.epam.training.domain.model.Trainee;
import java.util.Optional;

public interface TraineeDao {
    Trainee create(Trainee trainee);
    Trainee update(Trainee trainee);
    void delete(Long id);
    Optional<Trainee> select(Long id);
    Optional<Trainee> selectByUsername(String username);
    boolean existsByUsername(String username);
}