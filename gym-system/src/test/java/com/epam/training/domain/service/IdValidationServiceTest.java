package com.epam.training.domain.service;

import com.epam.training.domain.exception.ValidationException;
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
        assertThrows(ValidationException.class, () -> IdValidationService.validateId(id, "ID"));
    }

    @Test
    void rejectsNullId() {
        assertThrows(ValidationException.class, () -> IdValidationService.validateId(null, "ID"));
    }
}
