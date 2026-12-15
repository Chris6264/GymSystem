package com.epam.training.application.dto;

import java.time.Duration;
import java.time.LocalDate;

public record TrainingSummary(
        String trainingName,
        LocalDate trainingDate,
        String trainingType,
        Duration trainingDuration,
        String trainerName,
        String traineeName
) {}