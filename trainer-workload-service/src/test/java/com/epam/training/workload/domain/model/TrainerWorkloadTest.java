package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class TrainerWorkloadTest {

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private final YearMonth december = YearMonth.of(2026, 12);

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    private WorkloadChange change(long duration, ActionType action) {
        return new WorkloadChange(trainer, date, duration, action);
    }

    @Test
    void shouldReturnZeroForUnknownMonth() {
        assertEquals(0L, TrainerWorkload.empty(trainer).monthlyDuration(december));
    }

    @Test
    void shouldAddTrainingDuration() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD));

        assertEquals(60L, workload.monthlyDuration(december));
    }

    @Test
    void shouldAccumulateTrainingDurations() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD))
                .apply(change(90, ActionType.ADD));

        assertEquals(150L, workload.monthlyDuration(december));
    }

    @Test
    void shouldSubtractTrainingDuration() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(120, ActionType.ADD))
                .apply(change(30, ActionType.DELETE));

        assertEquals(90L, workload.monthlyDuration(december));
    }

    @Test
    void shouldAllowZeroMonthlyDuration() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD))
                .apply(change(60, ActionType.DELETE));

        assertEquals(0L, workload.monthlyDuration(december));
    }

    @Test
    void shouldRejectNegativeMonthlyWorkload() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD));

        assertThrows(WorkloadConflictException.class,
                () -> workload.apply(change(90, ActionType.DELETE)));

        assertEquals(60L, workload.monthlyDuration(december));
    }

    @Test
    void shouldRejectDeletionFromUnknownMonth() {
        var workload = TrainerWorkload.empty(trainer);

        assertThrows(WorkloadConflictException.class,
                () -> workload.apply(change(60, ActionType.DELETE)));
    }

    @Test
    void shouldKeepDifferentMonthsIndependent() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD))
                .apply(new WorkloadChange(trainer,
                        LocalDate.of(2026, 11, 15), 90, ActionType.ADD));

        assertEquals(60L, workload.monthlyDuration(december));
        assertEquals(90L, workload.monthlyDuration(YearMonth.of(2026, 11)));
    }

    @Test
    void shouldKeepDifferentYearsIndependent() {
        var workload = TrainerWorkload.empty(trainer)
                .apply(change(60, ActionType.ADD))
                .apply(new WorkloadChange(trainer,
                        LocalDate.of(2027, 12, 15), 120, ActionType.ADD));

        assertEquals(60L, workload.monthlyDuration(december));
        assertEquals(120L, workload.monthlyDuration(YearMonth.of(2027, 12)));
    }

    @Test
    void shouldRejectChangesForDifferentTrainer() {
        var other = new TrainerDetails("John.Smith", "John", "Smith", true);
        var workload = TrainerWorkload.empty(trainer);

        assertThrows(ValidationException.class,
                () -> workload.apply(new WorkloadChange(
                        other, date, 60, ActionType.ADD)));
    }

    @Test
    void shouldUpdateTrainerDetails() {
        var updated = new TrainerDetails("Jane.Smith", "Jane", "Doe", false);

        var workload = TrainerWorkload.empty(trainer)
                .apply(new WorkloadChange(updated, date, 60, ActionType.ADD));

        assertEquals(updated, workload.trainer());
        assertFalse(workload.trainer().active());
    }

    @Test
    void shouldPreserveOriginalWorkload() {
        var original = TrainerWorkload.empty(trainer);
        var updated = original.apply(change(60, ActionType.ADD));

        assertEquals(0L, original.monthlyDuration(december));
        assertEquals(60L, updated.monthlyDuration(december));
    }

    @Test
    void shouldProtectMonthlyDurationsFromExternalChanges() {
        Map<YearMonth, Long> durations = new HashMap<>();
        durations.put(december, 60L);

        var workload = new TrainerWorkload(trainer, durations);

        durations.put(december, 120L);

        assertEquals(60L, workload.monthlyDuration(december));

        assertThrows(UnsupportedOperationException.class,
                () -> workload.monthlyDurations().put(december, 180L));
    }

    @Test
    void shouldRejectDurationOverflow() {
        var workload = new TrainerWorkload(trainer,
                Map.of(december, Long.MAX_VALUE));

        assertThrows(WorkloadConflictException.class,
                () -> workload.apply(change(1, ActionType.ADD)));
    }

    @Test
    void shouldRejectInvalidInitialWorkload() {
        assertThrows(ValidationException.class,
                () -> new TrainerWorkload(trainer, Map.of(december, -1L)));
    }

    @Test
    void shouldRejectMissingTrainer() {
        assertThrows(ValidationException.class,
                () -> new TrainerWorkload(null, Map.of()));
    }

    @Test
    void shouldRejectMissingDurations() {
        assertThrows(ValidationException.class,
                () -> new TrainerWorkload(trainer, null));
    }

    @Test
    void shouldRejectMissingPeriod() {
        var workload = TrainerWorkload.empty(trainer);

        assertThrows(ValidationException.class,
                () -> workload.monthlyDuration(null));
    }

    @Test
    void shouldRejectMissingChange() {
        var workload = TrainerWorkload.empty(trainer);

        assertThrows(ValidationException.class,
                () -> workload.apply(null));
    }
}