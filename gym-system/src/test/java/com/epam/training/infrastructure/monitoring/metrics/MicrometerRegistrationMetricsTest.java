package com.epam.training.infrastructure.monitoring.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MicrometerRegistrationMetricsTest {

    private SimpleMeterRegistry registry;
    private MicrometerRegistrationMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new MicrometerRegistrationMetrics(registry);
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clear();
        registry.close();
    }

    @Test
    void shouldInitializeCountersAtZero() {
        assertEquals(0.0, count("trainer"));
        assertEquals(0.0, count("trainee"));
    }

    @Test
    void shouldRecordTrainerRegistration() {
        metrics.recordTrainerRegistration();

        assertEquals(1.0, count("trainer"));
        assertEquals(0.0, count("trainee"));
    }

    @Test
    void shouldRecordTraineeRegistration() {
        metrics.recordTraineeRegistration();

        assertEquals(0.0, count("trainer"));
        assertEquals(1.0, count("trainee"));
    }

    @Test
    void shouldMaintainIndependentCounters() {
        metrics.recordTrainerRegistration();
        metrics.recordTrainerRegistration();
        metrics.recordTraineeRegistration();

        assertEquals(2.0, count("trainer"));
        assertEquals(1.0, count("trainee"));
    }

    @Test
    void shouldIncrementCountersOnlyAfterCommit() {
        beginTransaction();

        metrics.recordTrainerRegistration();
        metrics.recordTraineeRegistration();

        assertEquals(0.0, count("trainer"));
        assertEquals(0.0, count("trainee"));

        completeTransaction(TransactionSynchronization.STATUS_COMMITTED);

        assertEquals(1.0, count("trainer"));
        assertEquals(1.0, count("trainee"));
    }

    @Test
    void shouldNotIncrementCountersAfterRollback() {
        beginTransaction();

        metrics.recordTrainerRegistration();
        metrics.recordTraineeRegistration();

        completeTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);

        assertEquals(0.0, count("trainer"));
        assertEquals(0.0, count("trainee"));
    }

    @Test
    void shouldNotIncrementWithoutTransactionSynchronization() {
        TransactionSynchronizationManager.setActualTransactionActive(true);

        metrics.recordTrainerRegistration();
        metrics.recordTraineeRegistration();

        assertEquals(0.0, count("trainer"));
        assertEquals(0.0, count("trainee"));
    }

    private void beginTransaction() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    private void completeTransaction(int status) {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private double count(String profile) {
        return registry.get("gym.registrations")
                .tag("profile", profile)
                .counter()
                .count();
    }
}