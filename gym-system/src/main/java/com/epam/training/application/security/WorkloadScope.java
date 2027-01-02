package com.epam.training.application.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum WorkloadScope {

    READ("workload.read"),
    WRITE("workload.write");

    private final String value;
}