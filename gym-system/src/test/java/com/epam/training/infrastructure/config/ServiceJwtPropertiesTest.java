package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ServiceJwtPropertiesTest {

    @Test
    void shouldAcceptValidConfiguration() {
        var properties = new ServiceJwtProperties(
                "gym-system-internal",
                "trainer-workload-service",
                Duration.ofSeconds(60)
        );

        assertEquals(Duration.ofSeconds(60), properties.accessTokenTtl());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidIssuer(String issuer) {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtProperties(
                        issuer, "trainer-workload-service", Duration.ofSeconds(60)
                ));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidAudience(String audience) {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtProperties(
                        "gym-system-internal", audience, Duration.ofSeconds(60)
                ));
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 301, 900})
    void shouldRejectInvalidTokenDuration(long seconds) {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtProperties(
                        "gym-system-internal",
                        "trainer-workload-service",
                        Duration.ofSeconds(seconds)
                ));
    }

    @Test
    void shouldRejectNullDuration() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtProperties(
                        "gym-system-internal", "trainer-workload-service", null
                ));
    }

    @Test
    void shouldRejectFractionalDuration() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtProperties(
                        "gym-system-internal",
                        "trainer-workload-service",
                        Duration.ofMillis(1500)
                ));
    }
}