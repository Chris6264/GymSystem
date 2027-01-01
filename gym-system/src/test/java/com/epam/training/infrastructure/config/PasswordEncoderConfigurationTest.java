package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderConfigurationTest {

    private final BCryptPasswordEncoder encoder =
            new SecurityConfig().passwordEncoder();

    @Test
    void shouldMatchValidPassword() {

        String password = "SecurePassword123";
        String encoded = encoder.encode(password);

        assertTrue(encoder.matches(password, encoded));
        assertFalse(encoder.matches("IncorrectPassword", encoded));
    }

    @Test
    void shouldRejectBlankPassword() {

        String encoded = encoder.encode("SecurePassword123");

        assertFalse(encoder.matches(" ", encoded));
        assertFalse(encoder.matches("", encoded));
    }

    @Test
    void shouldRejectPasswordExceeding72Bytes() {

        String password = "a".repeat(72);
        String encoded = encoder.encode(password);

        assertTrue(encoder.matches(password, encoded));
        assertFalse(encoder.matches(password + "b", encoded));
        assertFalse(encoder.matches("é".repeat(37), encoded));
    }
}