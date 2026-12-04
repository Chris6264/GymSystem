package com.epam.training;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class MainTest {

    @Test
    void shouldStartApplicationSuccessfully() {
        assertDoesNotThrow(() -> Main.main(new String[0]));
    }
}