package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TraineeValidationServiceTest {
    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(() -> TraineeValidationService.validateTrainee(TestData.trainee()));
    }

    @Test
    void rejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TraineeValidationService.validateTrainee(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTraineeIdInvalid() {
        var entity = TestData.trainee();
        entity.setTraineeId(0L);
        assertThrows(IllegalArgumentException.class, () -> TraineeValidationService.validateTrainee(entity));
    }

    @Test
    void rejectsDateOfBirthInvalid() {
        var entity = TestData.trainee();
        entity.setDateOfBirth(LocalDate.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> TraineeValidationService.validateTrainee(entity));
    }
}
