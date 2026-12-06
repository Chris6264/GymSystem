package com.epam.training.application.dto;

import java.time.LocalDate;

public record TraineeTrainingCriteria(LocalDate fromDate, LocalDate toDate, String trainerName, Long trainingTypeId) { }