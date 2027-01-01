package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Training type catalog entry")
public record TrainingTypeResponse(
        @Schema(description = "Unique training type identifier", example = "1") Long trainingTypeId,
        @Schema(description = "Training type name", example = "Cardio") String trainingTypeName) {}