package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Reference to a registered trainer")
public record TrainerReferenceRequest(
        @NotBlank
        @Schema(description = "Trainer username", example = "Daniel.Smith")
        String username
) {}