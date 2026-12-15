package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Training session associated with a trainee")
public record TraineeTrainingResponse(
        @Schema(example = "Morning Cardio") String trainingName,
        @Schema(example = "2026-12-15") LocalDate trainingDate,
        @Schema(example = "Cardio") String trainingType,
        @Schema(description = "Training duration in minutes", example = "60") Long trainingDuration,
        @Schema(example = "Daniel Johnson") String trainerName
) {}