package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Summary of an assigned trainee")
public record TraineeSummaryResponse(
        @Schema(example = "Emily.Smith") String username,
        @Schema(example = "Emily") String firstName,
        @Schema(example = "Johnson") String lastName
) {}