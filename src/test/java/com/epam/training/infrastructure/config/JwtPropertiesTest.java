package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class JwtPropertiesTest {

    private static final String ISSUER = "gym-system";
    private static final String AUDIENCE = "gym-system-api";
    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private static final String SECRET = "test-secret-value";

    @Test
    void shouldAcceptValidProperties() {
        var properties = new JwtProperties(ISSUER, AUDIENCE, TOKEN_TTL, SECRET);

        assertEquals(ISSUER, properties.issuer());
        assertEquals(AUDIENCE, properties.audience());
        assertEquals(TOKEN_TTL, properties.accessTokenTtl());
        assertEquals(SECRET, properties.secret());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectInvalidIssuer(String issuer) {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(issuer, AUDIENCE, TOKEN_TTL, SECRET));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectInvalidAudience(String audience) {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, audience, TOKEN_TTL, SECRET));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectInvalidSecret(String secret) {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, AUDIENCE, TOKEN_TTL, secret));
    }

    @Test
    void shouldRejectNullTokenDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, AUDIENCE, null, SECRET));
    }

    @Test
    void shouldRejectZeroTokenDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, AUDIENCE, Duration.ZERO, SECRET));
    }

    @Test
    void shouldRejectNegativeTokenDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, AUDIENCE, Duration.ofSeconds(-1), SECRET));
    }

    @Test
    void shouldRejectTokenDurationShorterThanOneSecond() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtProperties(ISSUER, AUDIENCE, Duration.ofMillis(999), SECRET));
    }

    @Test
    void shouldAcceptMinimumTokenDuration() {
        var properties = new JwtProperties(
                ISSUER, AUDIENCE, Duration.ofSeconds(1), SECRET);

        assertEquals(Duration.ofSeconds(1), properties.accessTokenTtl());
    }

    @Test
    void shouldRedactSecretFromStringRepresentation() {
        var properties = new JwtProperties(ISSUER, AUDIENCE, TOKEN_TTL, SECRET);

        String representation = properties.toString();

        assertFalse(representation.contains(SECRET));
        assertTrue(representation.contains("secret=REDACTED"));
        assertTrue(representation.contains(ISSUER));
        assertTrue(representation.contains(AUDIENCE));
    }
}