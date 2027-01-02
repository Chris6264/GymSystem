package com.epam.training.workload.infrastructure.persistence.dao.jpa;

import com.epam.training.workload.application.port.in.WorkloadUseCase;
import com.epam.training.workload.application.port.out.WorkloadDao;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import com.epam.training.workload.domain.model.ActionType;
import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.domain.model.WorkloadChange;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:workload_persistence_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class JpaWorkloadDaoIntegrationTest {

    @Autowired
    private WorkloadDao workloadDao;

    @Autowired
    private WorkloadUseCase workloadUseCase;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    private final YearMonth period = YearMonth.of(2026, 12);

    @BeforeEach
    void clearData() {
        jdbcTemplate.update("DELETE FROM monthly_workloads");
        jdbcTemplate.update("DELETE FROM trainer_workloads");
    }

    private WorkloadChange change(long duration, ActionType action) {
        return new WorkloadChange(trainer, date, duration, action);
    }

    @Test
    void shouldPersistTrainerWorkload() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));

        var stored = workloadDao.selectByUsername(trainer.username()).orElseThrow();

        assertEquals(trainer, stored.trainer());
        assertEquals(60L, stored.monthlyDuration(period));
    }

    @Test
    void shouldUpdateExistingWorkload() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));
        workloadUseCase.updateWorkload(change(90, ActionType.ADD));

        assertEquals(150L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM monthly_workloads", Long.class));
    }

    @Test
    void shouldSubtractTrainingDuration() {
        workloadUseCase.updateWorkload(change(120, ActionType.ADD));
        workloadUseCase.updateWorkload(change(30, ActionType.DELETE));

        assertEquals(90L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));
    }

    @Test
    void shouldPersistZeroDurationAfterCompleteDeletion() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));
        workloadUseCase.updateWorkload(change(60, ActionType.DELETE));

        assertEquals(0L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));
    }

    @Test
    void shouldKeepDifferentMonthsAndYearsIndependent() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));

        workloadUseCase.updateWorkload(new WorkloadChange(
                trainer, LocalDate.of(2026, 11, 15), 90, ActionType.ADD));

        workloadUseCase.updateWorkload(new WorkloadChange(
                trainer, LocalDate.of(2027, 12, 15), 120, ActionType.ADD));

        assertEquals(60L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));

        assertEquals(90L,
                workloadUseCase.getMonthlyDuration(
                        trainer.username(), YearMonth.of(2026, 11)));

        assertEquals(120L,
                workloadUseCase.getMonthlyDuration(
                        trainer.username(), YearMonth.of(2027, 12)));
    }

    @Test
    void shouldKeepDifferentTrainersIndependent() {
        var other = new TrainerDetails("John.Smith", "John", "Smith", true);

        workloadUseCase.updateWorkload(change(60, ActionType.ADD));

        workloadUseCase.updateWorkload(
                new WorkloadChange(other, date, 90, ActionType.ADD));

        assertEquals(60L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));

        assertEquals(90L,
                workloadUseCase.getMonthlyDuration(other.username(), period));
    }

    @Test
    void shouldRollbackRejectedDeletion() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));

        assertThrows(WorkloadConflictException.class,
                () -> workloadUseCase.updateWorkload(change(90, ActionType.DELETE)));

        assertEquals(60L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));
    }

    @Test
    void shouldNotCreateWorkloadAfterRejectedDeletion() {
        assertThrows(WorkloadConflictException.class,
                () -> workloadUseCase.updateWorkload(change(60, ActionType.DELETE)));

        assertTrue(workloadDao.selectByUsername(trainer.username()).isEmpty());
    }

    @Test
    void shouldReturnEmptyForUnknownTrainer() {
        assertTrue(workloadDao.selectByUsername("Unknown.User").isEmpty());
    }

    @Test
    void shouldUpdateTrainerDetails() {
        workloadUseCase.updateWorkload(change(60, ActionType.ADD));

        var updated = new TrainerDetails(
                trainer.username(), "Jane", "Doe", false);

        workloadUseCase.updateWorkload(
                new WorkloadChange(updated, date, 30, ActionType.ADD));

        var stored = workloadDao.selectByUsername(trainer.username()).orElseThrow();

        assertEquals(updated, stored.trainer());
        assertEquals(90L, stored.monthlyDuration(period));
    }

    @Test
    void shouldRejectWorkloadWithDifferentUsername() {
        var other = new TrainerDetails("Other.User", "Other", "User", true);

        assertThrows(InvalidDataAccessApiUsageException.class,
                () -> workloadDao.updateAtomically(
                        trainer.username(),
                        current -> TrainerWorkload.empty(other)));

        assertTrue(workloadDao.selectByUsername(trainer.username()).isEmpty());
    }

    @Test
    void shouldHandleConcurrentWorkloadUpdatesWithoutLosingData() throws Exception {
        int concurrentRequests = 10;

        var startSignal = new CountDownLatch(1);
        var futures = new ArrayList<Future<TrainerWorkload>>();

        try (var executor = Executors.newFixedThreadPool(concurrentRequests)) {
            for (int i = 0; i < concurrentRequests; i++) {
                futures.add(executor.submit(() -> {
                    startSignal.await();

                    return workloadUseCase.updateWorkload(
                            change(60, ActionType.ADD));
                }));
            }

            startSignal.countDown();

            for (var future : futures)
                future.get(30, TimeUnit.SECONDS);
        }

        assertEquals(600L,
                workloadUseCase.getMonthlyDuration(trainer.username(), period));

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM monthly_workloads", Long.class));
    }

    @Test
    void shouldRollbackWhenDatabaseRejectsUpdateAndReleaseLock() throws Exception {
        var trainer = new TrainerDetails(
                "Jane.Smith", "Jane", "Smith", true
        );

        var date = LocalDate.of(2026, 12, 15);
        var period = YearMonth.from(date);

        var initial = new TrainerWorkload(
                trainer, Map.of(period, 120L)
        );

        workloadDao.updateAtomically(
                trainer.username(), current -> initial
        );

        var invalidTrainer = new TrainerDetails(
                trainer.username(),
                "A".repeat(101),
                trainer.lastName(),
                false
        );

        var invalid = new TrainerWorkload(
                invalidTrainer, Map.of(period, 180L)
        );

        assertThrows(DataIntegrityViolationException.class,
                () -> workloadDao.updateAtomically(
                        trainer.username(), current -> invalid
                ));

        var persisted = workloadDao.selectByUsername(
                trainer.username()
        ).orElseThrow();

        assertEquals(initial, persisted);
        assertEquals(120L, persisted.monthlyDuration(period));
        assertTrue(persisted.trainer().active());

        var validChange = new WorkloadChange(
                trainer, date, 30L, ActionType.ADD
        );

        var executor = Executors.newSingleThreadExecutor(
                Thread.ofVirtual().factory()
        );

        try {
            var future = executor.submit(() ->
                    workloadDao.updateAtomically(
                            trainer.username(),
                            current -> current.orElseThrow().apply(validChange)
                    )
            );

            var result = future.get(5, TimeUnit.SECONDS);

            assertEquals(150L, result.monthlyDuration(period));

            assertEquals(result, workloadDao.selectByUsername(
                    trainer.username()
            ).orElseThrow());

        } finally {
            executor.shutdownNow();
        }
    }}