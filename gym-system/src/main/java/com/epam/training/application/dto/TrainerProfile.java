package com.epam.training.application.dto;

import com.epam.training.domain.model.TrainingType;

import java.util.List;

public record TrainerProfile(
        String username,
        String firstName,
        String lastName,
        TrainingType specialization,
        boolean active,
        List<TraineeSummary> trainees
) {}