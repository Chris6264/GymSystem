package com.epam.training.workload.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties(prefix = "workload.security.jwt")
public record WorkloadJwtProperties(String issuer, String audience, Resource publicKey) {
    public WorkloadJwtProperties {
        if (issuer == null || issuer.isBlank()) throw new IllegalArgumentException("Service JWT issuer is required");

        if (audience == null || audience.isBlank()) throw new IllegalArgumentException("Service JWT audience is required");

        if (publicKey == null) throw new IllegalArgumentException("Service JWT public key is required");
    }
}