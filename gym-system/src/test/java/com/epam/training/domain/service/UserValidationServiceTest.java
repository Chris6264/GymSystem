package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserValidationServiceTest {

    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(
                () -> UserValidationService.validateUser(
                        TestData.trainee()
                )
        );
    }

    @Test
    void rejectsNullEntity() {
        assertThrows(
                ValidationException.class,
                () -> UserValidationService.validateUser(null)
        );
    }

    @Test
    void acceptsNullUserId() {
        var entity = TestData.trainee();
        entity.setUserId(null);

        assertDoesNotThrow(
                () -> UserValidationService.validateUser(entity)
        );
    }

    @Test
    void rejectsFirstNameInvalid() {
        var entity = TestData.trainee();
        entity.setFirstName("");

        assertThrows(
                ValidationException.class,
                () -> UserValidationService.validateUser(entity)
        );
    }

    @Test
    void rejectsLastNameInvalid() {
        var entity = TestData.trainee();
        entity.setLastName(" ");

        assertThrows(
                ValidationException.class,
                () -> UserValidationService.validateUser(entity)
        );
    }

    @Test
    void rejectsFirstNameNull() {
        var entity = TestData.trainee();
        entity.setFirstName(null);

        assertThrows(
                ValidationException.class,
                () -> UserValidationService.validateUser(entity)
        );
    }

    @Test
    void rejectsLastNameNull() {
        var entity = TestData.trainee();
        entity.setLastName(null);

        assertThrows(
                ValidationException.class,
                () -> UserValidationService.validateUser(entity)
        );
    }
}