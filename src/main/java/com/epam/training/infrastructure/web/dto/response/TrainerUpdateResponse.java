package com.epam.training.infrastructure.web.dto.response;

import java.util.List;

public record TrainerUpdateResponse(
        String username,
        String firstName,
        String lastName,
        TrainingTypeResponse specialization,
        boolean isActive,
        List<TraineeSummaryResponse> trainees
) {}