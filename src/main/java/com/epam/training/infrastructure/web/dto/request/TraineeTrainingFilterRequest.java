package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Schema(description = "Optional trainee training search filters")
public record TraineeTrainingFilterRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Schema(description = "Inclusive start date", example = "2026-12-01")
        LocalDate fromDate,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Schema(description = "Inclusive end date", example = "2026-12-31")
        LocalDate toDate,

        @Schema(description = "Partial trainer name for case-insensitive search", example = "Daniel")
        String trainerName,

        @Positive
        @Schema(description = "Training type identifier", example = "1")
        Long trainingTypeId
) {}