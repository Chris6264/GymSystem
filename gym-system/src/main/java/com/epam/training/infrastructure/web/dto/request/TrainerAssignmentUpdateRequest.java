package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Schema(description = "Replacement of a trainee's assigned trainer list")
public record TrainerAssignmentUpdateRequest(
        @NotNull
        @Schema(description = "Complete list of trainers to assign. An empty list removes all assignments.")
        List<@NotNull @Valid TrainerReferenceRequest> trainers
) {}