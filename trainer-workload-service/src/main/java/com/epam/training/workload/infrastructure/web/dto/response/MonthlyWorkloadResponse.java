package com.epam.training.workload.infrastructure.web.dto.response;

public record MonthlyWorkloadResponse(String trainerUsername, int year, int month, long trainingSummaryDuration) {}