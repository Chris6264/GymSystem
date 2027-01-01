package com.epam.training.workload.application.exception;

public class WorkloadNotFoundException extends RuntimeException {
    public WorkloadNotFoundException(String message) {
        super(message);
    }
}
