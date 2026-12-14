package com.epam.training.infrastructure.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record TrainerReferenceRequest(@NotBlank String username) { }