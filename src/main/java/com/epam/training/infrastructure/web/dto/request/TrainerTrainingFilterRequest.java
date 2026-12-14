package com.epam.training.infrastructure.web.dto.request;

import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

public record TrainerTrainingFilterRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        String traineeName
) {}