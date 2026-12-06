package com.epam.training.domain.service;

import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainingValidationServiceTest {

    @Test
    void acceptsValidEntity() {
        var entity = newTraining();

        assertDoesNotThrow(
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullEntity() {
        assertThrows(
                NullPointerException.class,
                () -> TrainingValidationService.validateForCreation(null)
        );
    }

    @Test
    void rejectsAssignedTrainingId() {
        var entity = newTraining();
        entity.setTrainingId(1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidTraineeId() {
        var entity = newTraining();
        entity.setTraineeId(0L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTraineeId() {
        var entity = newTraining();
        entity.setTraineeId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidTrainerId() {
        var entity = newTraining();
        entity.setTrainerId(0L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTrainerId() {
        var entity = newTraining();
        entity.setTrainerId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsBlankTrainingName() {
        var entity = newTraining();
        entity.setTrainingName("");

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTrainingName() {
        var entity = newTraining();
        entity.setTrainingName(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTrainingType() {
        var entity = newTraining();
        entity.setTrainingType(null);

        assertThrows(
                NullPointerException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidTrainingTypeId() {
        var entity = newTraining();
        entity.getTrainingType().setTrainingTypeId(0L);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsTrainingTypeWithoutName() {
        var entity = newTraining();
        entity.getTrainingType().setTrainingTypeName(null);

        assertDoesNotThrow(
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTrainingDate() {
        var entity = newTraining();
        entity.setTrainingDate(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNullTrainingDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsZeroTrainingDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(Duration.ZERO);

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsNegativeTrainingDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(Duration.ofMinutes(-1));

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsFractionalSecondDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(Duration.ofMillis(1500));

        assertThrows(
                IllegalArgumentException.class,
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsWholeSecondDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(Duration.ofSeconds(30));

        assertDoesNotThrow(
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsPositiveTrainingDuration() {
        var entity = newTraining();
        entity.setTrainingDuration(Duration.ofHours(1));

        assertDoesNotThrow(
                () -> TrainingValidationService.validateForCreation(entity)
        );
    }

    private Training newTraining() {
        Training training = TestData.training();

        training.setTrainingId(null);

        return training;
    }
}