package com.epam.training.application.dto;

import java.time.Duration;
import java.time.LocalDate;

public record TrainingCreationRequest(String traineeUsername, String trainerUsername, String trainingName, LocalDate trainingDate, Duration trainingDuration) {}