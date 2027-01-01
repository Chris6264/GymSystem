package com.epam.training.application.port.out;

public interface TrainingMetrics {
    void recordCreation(long durationNanos, boolean methodSucceeded);
}
