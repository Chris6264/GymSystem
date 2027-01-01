package com.epam.training.workload.domain.exception;

public class WorkloadConflictException extends RuntimeException {
    public WorkloadConflictException(String message) {
        super(message);
    }
}
