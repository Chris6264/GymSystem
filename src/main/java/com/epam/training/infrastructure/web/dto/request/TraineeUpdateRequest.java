package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Schema(description = "Trainee profile update data")
public record TraineeUpdateRequest(
        @NotBlank @Size(max = 100)
        @Schema(description = "Trainee first name", example = "Emily")
        String firstName,

        @NotBlank @Size(max = 100)
        @Schema(description = "Trainee last name", example = "Johnson")
        String lastName,

        @PastOrPresent
        @Schema(description = "Optional date of birth", example = "2000-05-15")
        LocalDate dateOfBirth,

        @Schema(description = "Optional residential address", example = "Mazatlan, Sinaloa")
        String address,

        @NotNull
        @Schema(description = "Trainee active status", example = "true")
        Boolean isActive
) {}