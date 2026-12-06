package com.epam.training.application.dto;

import java.time.Duration;
import java.time.LocalDate;

public record TrainingCreationRequest(String traineeUsername, String trainingName, Long trainingTypeId, LocalDate trainingDate, Duration trainingDuration) { }