package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserValidationServiceTest {
    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(() -> UserValidationService.validateUser(TestData.trainee()));
    }

    @Test
    void rejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> UserValidationService.validateUser(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsUserIdInvalid() {
        var entity = TestData.trainee();
        entity.setUserId(0L);
        assertThrows(IllegalArgumentException.class, () -> UserValidationService.validateUser(entity));
    }

    @Test
    void rejectsFirstNameInvalid() {
        var entity = TestData.trainee();
        entity.setFirstName("");
        assertThrows(IllegalArgumentException.class, () -> UserValidationService.validateUser(entity));
    }

    @Test
    void rejectsLastNameInvalid() {
        var entity = TestData.trainee();
        entity.setLastName(" ");
        assertThrows(IllegalArgumentException.class, () -> UserValidationService.validateUser(entity));
    }

    @Test
    void rejectsFirstNameNull() {
        var entity = TestData.trainee();
        entity.setFirstName(null);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> UserValidationService.validateUser(entity));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsLastNameNull() {
        var entity = TestData.trainee();
        entity.setLastName(null);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> UserValidationService.validateUser(entity));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }
}
