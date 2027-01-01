package com.epam.training.support.fixture;

import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;

import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

public class TestDataFactory {
    public static Trainer createTrainer() {

        return new Trainer(
                null,
                "David",
                "Wilson",
                "David.Wilson." + UUID.randomUUID(),
                "DemoTrn001",
                true,
                null,
                createTrainingType()
        );
    }

    public static Trainee createTrainee() {

        return new Trainee(
                null,
                "John",
                "Smith",
                "John.Smith." + UUID.randomUUID(),
                "DemoTre001",
                true,
                null,
                LocalDate.of(2000, 1, 15),
                "Test address"
        );
    }

    public static Training createTraining(
            Long traineeId,
            Long trainerId) {

        return new Training(
                null,
                traineeId,
                trainerId,
                "Integration Test Training",
                createTrainingType(),
                LocalDate.of(2026, 12, 1),
                Duration.ofHours(1)
        );
    }

    public static TrainingType createTrainingType() {

        return new TrainingType(1L, "Cardio");
    }
}