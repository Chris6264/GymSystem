package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

public record TrainerWorkload(TrainerDetails trainer, Map<YearMonth, Long> monthlyDurations) {

    public TrainerWorkload {
        if (trainer == null) throw new ValidationException("Trainer details are required");

        if (monthlyDurations == null) throw new ValidationException("Monthly durations are required");

        monthlyDurations.forEach((period, duration) -> {
            if (period == null || duration == null || duration < 0)
                throw new ValidationException("Invalid monthly workload");
        });

        monthlyDurations = Map.copyOf(monthlyDurations);
    }

    public static TrainerWorkload empty(TrainerDetails trainer) { return new TrainerWorkload(trainer, Map.of()); }

    public long monthlyDuration(YearMonth period) {
        if (period == null) throw new ValidationException("Workload period is required");

        return monthlyDurations.getOrDefault(period, 0L);
    }

    public TrainerWorkload apply(WorkloadChange change) {
        if (change == null) throw new ValidationException("Workload change is required");

        if (!trainer.username().equals(change.trainer().username())) throw new ValidationException("Trainer username does not match");

        long current = monthlyDuration(change.period());

        long updated = switch (change.actionType()) {
            case ADD -> addDuration(current, change.durationMinutes());
            case DELETE -> deleteDuration(current, change.durationMinutes());
        };

        Map<YearMonth, Long> durations = new HashMap<>(monthlyDurations);
        durations.put(change.period(), updated);

        return new TrainerWorkload(change.trainer(), durations);
    }

    private long addDuration(long current, long duration) {
        try {
            return Math.addExact(current, duration);
        } catch (ArithmeticException exception) {
            throw new WorkloadConflictException("Monthly workload exceeds the supported duration");
        }
    }

    private long deleteDuration(long current, long duration) {
        if (duration > current) throw new WorkloadConflictException("Training duration exceeds the monthly workload");

        return current - duration;
    }
}