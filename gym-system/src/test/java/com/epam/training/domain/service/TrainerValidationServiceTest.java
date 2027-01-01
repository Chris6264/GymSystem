package com.epam.training.domain.service;

import com.epam.training.domain.model.Trainer;
import com.epam.training.support.TestData;

import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrainerValidationServiceTest {

    @Test
    void acceptsValidEntityForCreation() {
        var entity = newTrainer();

        assertDoesNotThrow(
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsValidEntityForUpdate() {
        assertDoesNotThrow(
                () -> TrainerValidationService.validateForUpdate(
                        TestData.trainer()
                )
        );
    }

    @Test
    void rejectsNullEntityForCreation() {
        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(null)
        );
    }

    @Test
    void rejectsNullEntityForUpdate() {
        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForUpdate(null)
        );
    }

    @Test
    void rejectsAssignedTrainerIdForCreation() {
        var entity = newTrainer();
        entity.setTrainerId(1L);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsAssignedUserIdForCreation() {
        var entity = newTrainer();
        entity.setUserId(1L);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidTrainerIdForUpdate() {
        var entity = TestData.trainer();
        entity.setTrainerId(0L);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void rejectsNullTrainerIdForUpdate() {
        var entity = TestData.trainer();
        entity.setTrainerId(null);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void acceptsNullUserIdForUpdate() {
        var entity = TestData.trainer();
        entity.setUserId(null);

        assertDoesNotThrow(
                () -> TrainerValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void rejectsNullSpecialization() {
        var entity = newTrainer();
        entity.setSpecialization(null);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidSpecializationId() {
        var entity = newTrainer();
        entity.getSpecialization().setTrainingTypeId(0L);

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidFirstName() {
        var entity = newTrainer();
        entity.setFirstName("");

        assertThrows(
                ValidationException.class,
                () -> TrainerValidationService.validateForCreation(entity)
        );
    }

    private Trainer newTrainer() {
        Trainer trainer = TestData.trainer();

        trainer.setTrainerId(null);
        trainer.setUserId(null);

        return trainer;
    }
}