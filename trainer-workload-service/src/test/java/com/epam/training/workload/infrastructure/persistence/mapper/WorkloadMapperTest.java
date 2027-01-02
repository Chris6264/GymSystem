package com.epam.training.workload.infrastructure.persistence.mapper;

import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.infrastructure.persistence.entity.TrainerWorkloadEntity;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorkloadMapperTest {

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);
    private static final YearMonth JANUARY = YearMonth.of(2027, 1);

    @Test
    void shouldMapDomainToEntity() {
        var workload = new TrainerWorkload(trainer, Map.of(
                DECEMBER, 120L,
                JANUARY, 60L
        ));

        var entity = WorkloadMapper.toEntity(workload);

        assertEquals(trainer.username(), entity.getUsername());
        assertEquals(trainer.firstName(), entity.getFirstName());
        assertEquals(trainer.lastName(), entity.getLastName());
        assertTrue(entity.isActive());

        assertEquals(Map.of(
                "2026-12", 120L,
                "2027-01", 60L
        ), entity.getMonthlyDurations());
    }

    @Test
    void shouldMapEntityToDomain() {
        var entity = new TrainerWorkloadEntity(
                trainer.username(),
                trainer.firstName(),
                trainer.lastName(),
                trainer.active()
        );

        entity.update("Jane", "Smith", true, Map.of(
                "2026-12", 120L,
                "2027-01", 60L
        ));

        var workload = WorkloadMapper.toDomain(entity);

        assertEquals(trainer, workload.trainer());
        assertEquals(120L, workload.monthlyDuration(DECEMBER));
        assertEquals(60L, workload.monthlyDuration(JANUARY));
        assertEquals(2, workload.monthlyDurations().size());
    }

    @Test
    void shouldPreserveWorkloadDuringRoundTripMapping() {
        var original = new TrainerWorkload(trainer, Map.of(
                DECEMBER, 120L,
                JANUARY, 0L
        ));

        var result = WorkloadMapper.toDomain(
                WorkloadMapper.toEntity(original)
        );

        assertEquals(original, result);
    }

    @Test
    void shouldMapEmptyMonthlyWorkload() {
        var original = TrainerWorkload.empty(trainer);

        var entity = WorkloadMapper.toEntity(original);
        var result = WorkloadMapper.toDomain(entity);

        assertTrue(entity.getMonthlyDurations().isEmpty());
        assertTrue(result.monthlyDurations().isEmpty());
        assertEquals(original, result);
    }

    @Test
    void shouldUpdateEntityWithoutChangingUsername() {
        var original = new TrainerWorkload(trainer, Map.of(
                DECEMBER, 120L,
                JANUARY, 60L
        ));

        var entity = WorkloadMapper.toEntity(original);

        var updatedTrainer = new TrainerDetails(
                trainer.username(), "Janet", "Brown", false
        );

        var updated = new TrainerWorkload(
                updatedTrainer, Map.of(DECEMBER, 180L)
        );

        WorkloadMapper.updateEntity(updated, entity);

        assertEquals(trainer.username(), entity.getUsername());
        assertEquals("Janet", entity.getFirstName());
        assertEquals("Brown", entity.getLastName());
        assertFalse(entity.isActive());

        assertEquals(Map.of("2026-12", 180L),
                entity.getMonthlyDurations());

        assertEquals(updated, WorkloadMapper.toDomain(entity));
    }

    @Test
    void shouldRejectUpdatingEntityWithDifferentUsername() {
        var original = new TrainerWorkload(
                trainer, Map.of(DECEMBER, 120L)
        );

        var entity = WorkloadMapper.toEntity(original);

        var anotherTrainer = new TrainerDetails(
                "John.Smith", "John", "Smith", true
        );

        var invalid = TrainerWorkload.empty(anotherTrainer);

        assertThrows(IllegalArgumentException.class,
                () -> WorkloadMapper.updateEntity(invalid, entity));

        assertEquals(original, WorkloadMapper.toDomain(entity));
    }
}