package com.epam.training.infrastructure.web.dto.request;

import jakarta.validation.constraints.NotNull;

public record ProfileStatusRequest(@NotNull Boolean isActive) {}