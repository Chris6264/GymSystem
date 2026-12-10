package com.epam.training.application.dto;

import java.time.LocalDate;

public record TraineeProfileUpdate(String firstName, String lastName, LocalDate dateOfBirth, String address, Boolean active) { }