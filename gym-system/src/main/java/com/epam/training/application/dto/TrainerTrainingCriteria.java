package com.epam.training.application.dto;

import java.time.LocalDate;

public record TrainerTrainingCriteria(LocalDate fromDate, LocalDate toDate, String traineeName) { }