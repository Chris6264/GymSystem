package com.epam.training.infrastructure.web.dto.response;

import java.time.LocalDate;

public record TraineeTrainingResponse(
        String trainingName,
        LocalDate trainingDate,
        String trainingType,
        Long trainingDuration,
        String trainerName
) {}