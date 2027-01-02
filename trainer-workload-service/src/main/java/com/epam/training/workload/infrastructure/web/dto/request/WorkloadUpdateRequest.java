package com.epam.training.workload.infrastructure.web.dto.request;

import com.epam.training.workload.domain.model.ActionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record WorkloadUpdateRequest(
        @NotBlank
        @Size(max = 100)
        String trainerUsername,

        @NotBlank
        @Size(max = 100)
        String trainerFirstName,

        @NotBlank
        @Size(max = 100)
        String trainerLastName,

        @NotNull
        Boolean isActive,

        @NotNull
        LocalDate trainingDate,

        @NotNull
        @Positive
        Long trainingDuration,

        @NotNull
        ActionType actionType
) {}