package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "User profile status update")
public record ProfileStatusRequest(
        @NotNull
        @Schema(description = "Requested active status", example = "true")
        Boolean isActive
) {}