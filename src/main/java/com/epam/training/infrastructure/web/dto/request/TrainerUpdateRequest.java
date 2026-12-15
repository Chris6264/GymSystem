package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Trainer profile update data")
public record TrainerUpdateRequest(
        @NotBlank @Size(max = 100)
        @Schema(description = "Trainer first name", example = "Daniel")
        String firstName,

        @NotBlank @Size(max = 100)
        @Schema(description = "Trainer last name", example = "Johnson")
        String lastName,

        @NotNull
        @Schema(description = "Trainer active status", example = "true")
        Boolean isActive
) {}