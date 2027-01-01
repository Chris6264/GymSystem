package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDate;
import java.time.YearMonth;
import static org.junit.jupiter.api.Assertions.*;

class WorkloadChangeTest {

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    @Test
    void shouldResolveTrainingPeriod() {
        var change = new WorkloadChange(trainer, date, 60, ActionType.ADD);

        assertEquals(YearMonth.of(2026, 12), change.period());
    }

    @Test
    void shouldRejectMissingTrainer() {
        assertThrows(ValidationException.class,
                () -> new WorkloadChange(null, date, 60, ActionType.ADD));
    }

    @Test
    void shouldRejectMissingTrainingDate() {
        assertThrows(ValidationException.class,
                () -> new WorkloadChange(trainer, null, 60, ActionType.ADD));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -60})
    void shouldRejectNonPositiveDuration(long duration) {
        assertThrows(ValidationException.class,
                () -> new WorkloadChange(trainer, date, duration, ActionType.ADD));
    }

    @Test
    void shouldRejectMissingAction() {
        assertThrows(ValidationException.class,
                () -> new WorkloadChange(trainer, date, 60, null));
    }
}