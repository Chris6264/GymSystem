package com.epam.training.workload.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;

import static org.junit.jupiter.api.Assertions.*;

class WorkloadJwtPropertiesTest {

    private final ByteArrayResource publicKey = new ByteArrayResource(new byte[0]);

    @Test
    void shouldAcceptValidProperties() {
        var properties = new WorkloadJwtProperties(
                "gym-system-internal",
                "trainer-workload-service",
                publicKey
        );

        assertEquals("gym-system-internal", properties.issuer());
        assertEquals("trainer-workload-service", properties.audience());
        assertSame(publicKey, properties.publicKey());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidIssuer(String issuer) {
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadJwtProperties(
                        issuer, "trainer-workload-service", publicKey));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectInvalidAudience(String audience) {
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadJwtProperties(
                        "gym-system-internal", audience, publicKey));
    }

    @Test
    void shouldRejectMissingPublicKey() {
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadJwtProperties(
                        "gym-system-internal", "trainer-workload-service", null));
    }
}