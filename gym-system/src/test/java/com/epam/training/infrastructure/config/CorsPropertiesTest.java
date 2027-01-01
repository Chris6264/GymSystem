package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CorsPropertiesTest {

    @Test
    void shouldAcceptValidOrigins() {
        var origins = List.of(
                "http://localhost:3000",
                "http://localhost:5173",
                "https://frontend.example.com"
        );

        var properties = new CorsProperties(origins);

        assertEquals(origins, properties.allowedOrigins());
    }

    @Test
    void shouldNormalizeOriginsAndRemoveDuplicates() {
        var properties = new CorsProperties(List.of(
                " http://localhost:3000 ",
                "http://localhost:3000",
                "",
                " ",
                "https://frontend.example.com"
        ));

        assertEquals(List.of(
                "http://localhost:3000",
                "https://frontend.example.com"
        ), properties.allowedOrigins());
    }

    @Test
    void shouldDefaultToEmptyOriginsWhenNull() {
        var properties = new CorsProperties(null);

        assertTrue(properties.allowedOrigins().isEmpty());
    }

    @Test
    void shouldAllowEmptyOriginsConfiguration() {
        var properties = new CorsProperties(List.of());

        assertTrue(properties.allowedOrigins().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "*",
            "null",
            "localhost:3000",
            "ftp://example.com",
            "https://*.example.com",
            "https://example.com/api",
            "https://example.com/",
            "https://example.com?parameter=value",
            "https://example.com#fragment",
            "https://user:password@example.com",
            "http://localhost:65536",
            "http://localhost:0",
            "https://",
            "invalid-origin"
    })
    void shouldRejectInvalidOrigins(String origin) {
        assertThrows(IllegalArgumentException.class,
                () -> new CorsProperties(List.of(origin)));
    }

    @Test
    void shouldRejectConfigurationContainingAnyInvalidOrigin() {
        assertThrows(IllegalArgumentException.class,
                () -> new CorsProperties(List.of(
                        "https://frontend.example.com",
                        "*"
                )));
    }

    @Test
    void shouldPreventModificationOfAllowedOrigins() {
        var properties = new CorsProperties(List.of("http://localhost:3000"));

        assertThrows(UnsupportedOperationException.class,
                () -> properties.allowedOrigins().add("https://other.example.com"));
    }
}