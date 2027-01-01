package com.epam.training.workload.application.port.out;

import com.epam.training.workload.domain.model.TrainerWorkload;
import java.util.Optional;
import java.util.function.Function;

public interface WorkloadDao {
    Optional<TrainerWorkload> selectByUsername(String username);

    TrainerWorkload updateAtomically(String username, Function<Optional<TrainerWorkload>, TrainerWorkload> updater);
}
