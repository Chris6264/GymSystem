package com.epam.training.infrastructure.monitoring.metrics;

import com.epam.training.application.port.out.RegistrationMetrics;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Component
public class MicrometerRegistrationMetrics implements RegistrationMetrics {

    private final Counter trainerRegistrations;
    private final Counter traineeRegistrations;

    public MicrometerRegistrationMetrics(MeterRegistry registry) {
        trainerRegistrations = createCounter(registry, "trainer");
        traineeRegistrations = createCounter(registry, "trainee");
    }

    @Override
    public void recordTrainerRegistration() {
        incrementAfterCommit(trainerRegistrations);
    }

    @Override
    public void recordTraineeRegistration() {
        incrementAfterCommit(traineeRegistrations);
    }

    private Counter createCounter(MeterRegistry registry, String profile) {
        return Counter.builder("gym.registrations")
                .description("Number of successful profile registrations")
                .tag("profile", profile)
                .register(registry);
    }

    private void incrementAfterCommit(Counter counter) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            counter.increment();
            return;
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("Cannot record registration metric without transaction synchronization");
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) counter.increment();
            }
        });
    }
}