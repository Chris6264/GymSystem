package com.epam.training.infrastructure.monitoring.metrics;

import com.epam.training.support.AbstractRestIntegrationTest;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MetricsIntegrationTest extends AbstractRestIntegrationTest {

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldIncrementCountersAfterSuccessfulRegistrations() throws Exception {
        double trainersBefore = registrations("trainer");
        double traineesBefore = registrations("trainee");

        registerTrainer("Carlos", "Ramirez", 1L);
        registerTrainee("Pedro", "Lopez");

        assertEquals(trainersBefore + 1, registrations("trainer"));
        assertEquals(traineesBefore + 1, registrations("trainee"));
    }

    @Test
    void shouldNotIncrementCounterAfterFailedRegistration() throws Exception {
        double before = registrations("trainee");

        call("POST", "/api/trainees", null,
                java.util.Map.of("firstName", "", "lastName", "Lopez"), 400);

        assertEquals(before, registrations("trainee"));
    }

    @Test
    void shouldNotIncrementCounterAfterRollback() {
        double before = registrations("trainee");
        double usersBefore = gauge("gym.users", "status", "active");

        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(transactionStatus -> {
            assertDoesNotThrow(() -> registerTrainee("Pedro", "Lopez"));

            assertEquals(before, registrations("trainee"));

            transactionStatus.setRollbackOnly();
        });

        assertEquals(before, registrations("trainee"));
        assertEquals(usersBefore, gauge("gym.users", "status", "active"));
    }

    @Test
    void shouldReflectRegisteredProfilesInGauges() throws Exception {
        double activeBefore = gauge("gym.users", "status", "active");
        double inactiveBefore = gauge("gym.users", "status", "inactive");
        double trainersBefore = gauge("gym.profiles", "profile", "trainer");
        double traineesBefore = gauge("gym.profiles", "profile", "trainee");

        registerTrainer("Carlos", "Ramirez", 1L);
        registerTrainee("Pedro", "Lopez");

        assertEquals(activeBefore + 2, gauge("gym.users", "status", "active"));
        assertEquals(inactiveBefore, gauge("gym.users", "status", "inactive"));
        assertEquals(trainersBefore + 1, gauge("gym.profiles", "profile", "trainer"));
        assertEquals(traineesBefore + 1, gauge("gym.profiles", "profile", "trainee"));
    }

    @Test
    void shouldRecordSuccessfulTrainingCreation() throws Exception {
        var trainer = registerTrainer("Carlos", "Ramirez", 1L);
        var trainee = registerTrainee("Pedro", "Lopez");

        long before = trainingCount("success");
        double durationBefore = trainingDuration("success");
        double trainingsBefore = gauge("gym.trainings");

        var payload = training(trainee, trainer, "Cardio Session", "2026-12-01", 60);

        mvc.perform(post("/api/trainings")
                        .header("Authorization", trainer.authorization())
                        .contentType("application/json")
                        .content(json.writeValueAsString(payload)))
                .andExpect(status().is2xxSuccessful());

        assertEquals(before + 1, trainingCount("success"));
        assertTrue(trainingDuration("success") > durationBefore);
        assertEquals(trainingsBefore + 1, gauge("gym.trainings"));
    }

    @Test
    void shouldRecordFailedTrainingCreation() throws Exception {
        var trainer = registerTrainer("Carlos", "Ramirez", 1L);
        var trainee = registerTrainee("Pedro", "Lopez");

        long failuresBefore = trainingCount("failure");
        long successesBefore = trainingCount("success");
        double trainingsBefore = gauge("gym.trainings");

        var anotherTrainer = registerTrainer("Mario", "Garcia", 1L);
        var payload = training(trainee, anotherTrainer, "Unauthorized Session", "2026-12-01", 60);

        call("POST", "/api/trainings", trainer, payload, 403);

        assertEquals(failuresBefore + 1, trainingCount("failure"));
        assertEquals(successesBefore, trainingCount("success"));
        assertEquals(trainingsBefore, gauge("gym.trainings"));
    }

    private double registrations(String profile) {
        return registry.get("gym.registrations").tag("profile", profile).counter().count();
    }

    private double gauge(String name, String... tags) {
        return registry.get(name).tags(tags).gauge().value();
    }

    private long trainingCount(String outcome) {
        return registry.get("gym.training.creation").tag("outcome", outcome).timer().count();
    }

    private double trainingDuration(String outcome) {
        return registry.get("gym.training.creation").tag("outcome", outcome).timer().totalTime(TimeUnit.NANOSECONDS);
    }
}