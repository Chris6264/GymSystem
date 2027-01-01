package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptPropertiesTest {

    @Test
    void shouldAcceptValidLoginAttemptPolicy() {
        var properties = new LoginAttemptProperties(3, Duration.ofMinutes(5));

        assertEquals(3, properties.maxAttempts());
        assertEquals(Duration.ofMinutes(5), properties.lockDuration());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveMaximumAttempts(int maxAttempts) {
        assertThrows(IllegalArgumentException.class,
                () -> new LoginAttemptProperties(maxAttempts, Duration.ofMinutes(5)));
    }

    @Test
    void shouldRejectNullLockDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new LoginAttemptProperties(3, null));
    }

    @Test
    void shouldRejectZeroLockDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new LoginAttemptProperties(3, Duration.ZERO));
    }

    @Test
    void shouldRejectNegativeLockDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new LoginAttemptProperties(3, Duration.ofMinutes(-5)));
    }

    @Test
    void shouldAcceptMinimumPositiveMaximumAttempts() {
        var properties = new LoginAttemptProperties(1, Duration.ofSeconds(1));

        assertEquals(1, properties.maxAttempts());
        assertEquals(Duration.ofSeconds(1), properties.lockDuration());
    }
}