package com.epam.training.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.net.URI;
import java.util.List;

@ConfigurationProperties(prefix = "gym.security.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : allowedOrigins.stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .distinct()
                .toList();

        allowedOrigins.forEach(CorsProperties::validateOrigin);
    }

    private static void validateOrigin(String origin) {
        URI uri = URI.create(origin);

        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getQuery() != null
                || uri.getFragment() != null
                || !uri.getRawPath().isEmpty()
                || uri.getPort() > 65535
                || uri.getPort() == 0)
            throw new IllegalArgumentException("Invalid CORS allowed origin: " + origin);
    }
}