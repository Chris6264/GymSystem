package com.epam.training.domain.service;

import com.epam.training.support.TestData;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainingTypeValidationServiceTest {

    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(
                () -> TrainingTypeValidationService.validateTrainingType(
                        TestData.type()
                )
        );
    }

    @Test
    void rejectsNullEntity() {
        assertThrows(
                NullPointerException.class,
                () -> TrainingTypeValidationService.validateTrainingType(null)
        );
    }

    @Test
    void rejectsZeroTrainingTypeId() {
        var entity = TestData.type();
        entity.setTrainingTypeId(0L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingTypeValidationService.validateTrainingType(entity)
        );
    }

    @Test
    void rejectsNegativeTrainingTypeId() {
        var entity = TestData.type();
        entity.setTrainingTypeId(-1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingTypeValidationService.validateTrainingType(entity)
        );
    }

    @Test
    void rejectsNullTrainingTypeId() {
        var entity = TestData.type();
        entity.setTrainingTypeId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingTypeValidationService.validateTrainingType(entity)
        );
    }

    @Test
    void acceptsNullTrainingTypeName() {
        var entity = TestData.type();
        entity.setTrainingTypeName(null);

        assertDoesNotThrow(
                () -> TrainingTypeValidationService.validateTrainingType(entity)
        );
    }

    @Test
    void acceptsBlankTrainingTypeName() {
        var entity = TestData.type();
        entity.setTrainingTypeName("");

        assertDoesNotThrow(
                () -> TrainingTypeValidationService.validateTrainingType(entity)
        );
    }
}