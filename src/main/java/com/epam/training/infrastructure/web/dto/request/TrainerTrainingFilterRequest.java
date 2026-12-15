package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Schema(description = "Optional trainer training search filters")
public record TrainerTrainingFilterRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Schema(description = "Inclusive start date", example = "2026-12-01")
        LocalDate fromDate,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Schema(description = "Inclusive end date", example = "2026-12-31")
        LocalDate toDate,

        @Schema(description = "Partial trainee name for case-insensitive search", example = "Emily")
        String traineeName
) {}