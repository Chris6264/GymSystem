package com.epam.training.application.dto;

import com.epam.training.domain.model.TrainingType;

public record TrainerSummary(String username, String firstName, String lastName, TrainingType specialization) {}