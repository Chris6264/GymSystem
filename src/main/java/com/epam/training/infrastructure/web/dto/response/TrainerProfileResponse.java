package com.epam.training.infrastructure.web.dto.response;

import java.util.List;

public record TrainerProfileResponse(
        String firstName,
        String lastName,
        TrainingTypeResponse specialization,
        boolean isActive,
        List<TraineeSummaryResponse> trainees
) {}