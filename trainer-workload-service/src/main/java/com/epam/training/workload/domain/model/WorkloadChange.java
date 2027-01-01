package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;
import java.time.LocalDate;
import java.time.YearMonth;

public record WorkloadChange(TrainerDetails trainer, LocalDate trainingDate, long durationMinutes, ActionType actionType) {
    public WorkloadChange {
        if (trainer == null) throw new ValidationException("Trainer details are required");

        if (trainingDate == null) throw new ValidationException("Training date is required");

        if (durationMinutes <= 0) throw new ValidationException("Training duration must be positive");

        if (actionType == null) throw new ValidationException("Action type is required");
    }

    public YearMonth period() { return YearMonth.from(trainingDate); }
}