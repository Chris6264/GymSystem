package com.epam.training.domain.service;

import com.epam.training.support.TestData;
import java.time.Duration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingValidationServiceTest {
    @Test
    void acceptsValidEntity() {
        assertDoesNotThrow(() -> TrainingValidationService.validateTraining(TestData.training()));
    }

    @Test
    void rejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainingValidationService.validateTraining(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTrainingIdInvalid() {
        var entity = TestData.training();
        entity.setTrainingId(0L);
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }

    @Test
    void rejectsTraineeIdInvalid() {
        var entity = TestData.training();
        entity.setTraineeId(0L);
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }

    @Test
    void rejectsTrainerIdInvalid() {
        var entity = TestData.training();
        entity.setTrainerId(0L);
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }

    @Test
    void rejectsTrainingNameInvalid() {
        var entity = TestData.training();
        entity.setTrainingName("");
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }

    @Test
    void rejectsTrainingTypeNull() {
        var entity = TestData.training();
        entity.setTrainingType(null);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainingValidationService.validateTraining(entity));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTrainingDateNull() {
        var entity = TestData.training();
        entity.setTrainingDate(null);
        RuntimeException exception = assertThrows(RuntimeException.class, () -> TrainingValidationService.validateTraining(entity));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
    }

    @Test
    void rejectsTrainingDurationInvalid() {
        var entity = TestData.training();
        entity.setTrainingDuration(Duration.ZERO);
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }

    @Test
    void rejectsTrainingDurationNegative() {
        var entity = TestData.training();
        entity.setTrainingDuration(Duration.ofMinutes(-1));
        assertThrows(IllegalArgumentException.class, () -> TrainingValidationService.validateTraining(entity));
    }
}
