package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Updated trainee profile")
public record TraineeUpdateResponse(
        @Schema(example = "Emily.Smith") String username,
        @Schema(example = "Emily") String firstName,
        @Schema(example = "Johnson") String lastName,
        @Schema(example = "2000-05-15") LocalDate dateOfBirth,
        @Schema(example = "Mazatlan, Sinaloa") String address,
        @Schema(example = "true") boolean isActive,
        @Schema(description = "Assigned trainers") List<TrainerSummaryResponse> trainers
) {}