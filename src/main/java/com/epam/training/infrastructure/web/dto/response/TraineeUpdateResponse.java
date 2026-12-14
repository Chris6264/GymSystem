package com.epam.training.infrastructure.web.dto.response;

import java.time.LocalDate;
import java.util.List;

public record TraineeUpdateResponse(
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        boolean isActive,
        List<TrainerSummaryResponse> trainers
) {}