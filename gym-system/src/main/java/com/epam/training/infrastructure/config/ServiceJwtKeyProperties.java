package com.epam.training.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties(prefix = "gym.security.service-jwt.keys")
public record ServiceJwtKeyProperties(Resource privateKey, Resource publicKey) {
    public ServiceJwtKeyProperties {
        if (privateKey == null) throw new IllegalArgumentException("Service JWT private key is required");

        if (publicKey == null) throw new IllegalArgumentException("Service JWT public key is required");
    }
}