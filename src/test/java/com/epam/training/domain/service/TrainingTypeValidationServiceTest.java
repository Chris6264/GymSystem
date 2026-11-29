package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingTypeValidationServiceTest {
    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(() -> TrainingTypeValidationService.validateTrainingType(TestData.type()));
    }

    @Test
    void rejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainingTypeValidationService.validateTrainingType(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTrainingTypeIdInvalid() {
        var entity = TestData.type();
        entity.setTrainingTypeId(0L);
        assertThrows(IllegalArgumentException.class, () -> TrainingTypeValidationService.validateTrainingType(entity));
    }

    @Test
    void rejectsTrainingTypeNameInvalid() {
        var entity = TestData.type();
        entity.setTrainingTypeName("");
        assertThrows(IllegalArgumentException.class, () -> TrainingTypeValidationService.validateTrainingType(entity));
    }
}
