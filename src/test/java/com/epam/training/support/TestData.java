package com.epam.training.support;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import java.time.Duration;
import java.time.LocalDate;

public final class TestData {
    private TestData() { }

    public static Trainee trainee() {
        return new Trainee(1L, "John", "Smith", "John.Smith", "Password12", true,
                1L, LocalDate.of(2000, 5, 15), "100 Main Street");
    }

    public static Trainer trainer() {
        return new Trainer(2L, "Jane", "Smith", "Jane.Smith", "Password12", true, 1L, type());
    }

    public static Training training() {
        return new Training(1L, 1L, 1L, "Cardio session", type(), LocalDate.now(), Duration.ofMinutes(60));
    }

    public static TrainingType type() {
        return new TrainingType(1L, "Cardio");
    }
}
