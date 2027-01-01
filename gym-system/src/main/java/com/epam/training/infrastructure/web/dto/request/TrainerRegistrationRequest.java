package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Trainer registration data")
public record TrainerRegistrationRequest(
        @NotBlank @Size(max = 100)
        @Schema(description = "Trainer first name", example = "Daniel")
        String firstName,

        @NotBlank @Size(max = 100)
        @Schema(description = "Trainer last name", example = "Smith")
        String lastName,

        @NotNull @Positive
        @Schema(description = "Training type identifier", example = "1")
        Long specializationId
) {}