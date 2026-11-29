package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerValidationServiceTest {
    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(() -> TrainerValidationService.validateTrainer(TestData.trainer()));
    }

    @Test
    void rejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainerValidationService.validateTrainer(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTrainerIdInvalid() {
        var entity = TestData.trainer();
        entity.setTrainerId(0L);
        assertThrows(IllegalArgumentException.class, () -> TrainerValidationService.validateTrainer(entity));
    }

    @Test
    void rejectsSpecializationNull() {
        var entity = TestData.trainer();
        entity.setSpecialization(null);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainerValidationService.validateTrainer(entity));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }
}
