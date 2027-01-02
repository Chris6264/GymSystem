package com.epam.training.workload.infrastructure.persistence.mapper;

import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.infrastructure.persistence.entity.TrainerWorkloadEntity;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

public class WorkloadMapper {

    public static TrainerWorkload toDomain(TrainerWorkloadEntity entity) {
        TrainerDetails trainer = new TrainerDetails(entity.getUsername(), entity.getFirstName(), entity.getLastName(), entity.isActive());

        Map<YearMonth, Long> durations = new HashMap<>();

        entity.getMonthlyDurations().forEach((period, duration) -> durations.put(YearMonth.parse(period), duration));

        return new TrainerWorkload(trainer, durations);
    }

    public static TrainerWorkloadEntity toEntity(TrainerWorkload domain) {
        TrainerDetails trainer = domain.trainer();

        TrainerWorkloadEntity entity = new TrainerWorkloadEntity(trainer.username(), trainer.firstName(), trainer.lastName(), trainer.active());

        updateEntity(domain, entity);

        return entity;
    }

    public static void updateEntity(TrainerWorkload domain, TrainerWorkloadEntity entity) {
        TrainerDetails trainer = domain.trainer();

        if (!entity.getUsername().equals(trainer.username())) throw new IllegalArgumentException("Trainer username does not match");

        Map<String, Long> durations = new HashMap<>();

        domain.monthlyDurations().forEach((period, duration) -> durations.put(period.toString(), duration));

        entity.update(trainer.firstName(), trainer.lastName(), trainer.active(), durations);
    }
}