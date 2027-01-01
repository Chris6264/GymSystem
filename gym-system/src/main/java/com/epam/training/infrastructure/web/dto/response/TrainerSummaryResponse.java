package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Summary of a trainer")
public record TrainerSummaryResponse(
        @Schema(example = "Daniel.Smith") String username,
        @Schema(example = "Daniel") String firstName,
        @Schema(example = "Johnson") String lastName,
        @Schema(description = "Trainer specialization") TrainingTypeResponse specialization
) {}