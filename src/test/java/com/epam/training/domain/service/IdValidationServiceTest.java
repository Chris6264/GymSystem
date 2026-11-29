package com.epam.training.domain.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdValidationServiceTest {
    @Test
    void acceptsPositiveId() {
        assertDoesNotThrow(() -> IdValidationService.validateId(1L, "ID"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void rejectsInvalidId(Long id) {
        assertThrows(IllegalArgumentException.class, () -> IdValidationService.validateId(id, "ID"));
    }

    @Test
    void rejectsNullId() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> IdValidationService.validateId(null, "ID"));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }
}
