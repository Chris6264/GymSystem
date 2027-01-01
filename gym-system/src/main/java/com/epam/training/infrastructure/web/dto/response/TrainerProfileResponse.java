package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Detailed trainer profile")
public record TrainerProfileResponse(
        @Schema(example = "Daniel") String firstName,
        @Schema(example = "Johnson") String lastName,
        @Schema(description = "Trainer specialization") TrainingTypeResponse specialization,
        @Schema(example = "true") boolean isActive,
        @Schema(description = "Assigned trainees") List<TraineeSummaryResponse> trainees
) {}