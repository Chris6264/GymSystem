package com.epam.training.domain.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UserCredentialsGeneratorTest {
    @Test
    void joinsFirstAndLastName() {
        assertEquals("John.Smith", UserCredentialsGenerator.generateUserName("John", "Smith"));
    }

    @Test
    void generatesTenCharacters() {
        for (int i = 0; i < 50; i++) {
            String password = UserCredentialsGenerator.generatePassword();
            assertNotNull(password);
            assertEquals(10, password.length());
        }
    }
}
