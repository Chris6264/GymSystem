package com.epam.training.infrastructure.monitoring.metrics;

import com.epam.training.application.port.out.TrainingMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class MicrometerTrainingMetrics implements TrainingMetrics {

    private final Timer success;
    private final Timer failure;
    private final Timer unknown;

    public MicrometerTrainingMetrics(MeterRegistry registry) {
        success = createTimer(registry, "success");
        failure = createTimer(registry, "failure");
        unknown = createTimer(registry, "unknown");
    }

    @Override
    public void recordCreation(long durationNanos, boolean methodSucceeded) {
        if (!methodSucceeded) {
            failure.record(durationNanos, TimeUnit.NANOSECONDS);
            return;
        }

        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            success.record(durationNanos, TimeUnit.NANOSECONDS);
            return;
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("Cannot determine training creation transaction outcome");
            unknown.record(durationNanos, TimeUnit.NANOSECONDS);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                Timer timer = switch (status) {
                    case STATUS_COMMITTED -> success;
                    case STATUS_ROLLED_BACK -> failure;
                    default -> unknown;
                };

                timer.record(durationNanos, TimeUnit.NANOSECONDS);
            }
        });
    }

    private Timer createTimer(MeterRegistry registry, String outcome) {
        return Timer.builder("gym.training.creation")
                .description("Training creation service execution time")
                .tag("outcome", outcome)
                .register(registry);
    }
}