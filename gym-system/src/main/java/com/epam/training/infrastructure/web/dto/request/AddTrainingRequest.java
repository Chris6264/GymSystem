package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

@Schema(description = "Request for creating a training session")
public record AddTrainingRequest(

        @NotBlank
        @Schema(description = "Registered trainee username", example = "Emily.Smith")
        String traineeUsername,

        @NotBlank
        @Schema(description = "Authenticated trainer username", example = "Daniel.Smith")
        String trainerUsername,

        @NotBlank
        @Schema(description = "Training session name", example = "Morning Cardio")
        String trainingName,

        @NotNull
        @Schema(description = "Training session date", example = "2026-12-15", format = "date")
        LocalDate trainingDate,

        @NotNull
        @Positive
        @Max(Long.MAX_VALUE / 60)
        @Schema(description = "Training duration in minutes", example = "60", minimum = "1")
        Long trainingDuration
) {}