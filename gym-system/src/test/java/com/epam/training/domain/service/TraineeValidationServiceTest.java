package com.epam.training.domain.service;

import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;

import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TraineeValidationServiceTest {

    @Test
    void acceptsValidEntityForCreation() {
        var entity = newTrainee();

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsValidEntityForUpdate() {
        assertDoesNotThrow(
                () -> TraineeValidationService.validateForUpdate(
                        TestData.trainee()
                )
        );
    }

    @Test
    void rejectsNullEntityForCreation() {
        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(null)
        );
    }

    @Test
    void rejectsNullEntityForUpdate() {
        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForUpdate(null)
        );
    }

    @Test
    void rejectsAssignedTraineeIdForCreation() {
        var entity = newTrainee();
        entity.setTraineeId(1L);

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsAssignedUserIdForCreation() {
        var entity = newTrainee();
        entity.setUserId(1L);

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidTraineeIdForUpdate() {
        var entity = TestData.trainee();
        entity.setTraineeId(0L);

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void rejectsNullTraineeIdForUpdate() {
        var entity = TestData.trainee();
        entity.setTraineeId(null);

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void acceptsNullUserIdForUpdate() {
        var entity = TestData.trainee();
        entity.setUserId(null);

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForUpdate(entity)
        );
    }

    @Test
    void rejectsFutureDateOfBirth() {
        var entity = newTrainee();
        entity.setDateOfBirth(LocalDate.now().plusDays(1));

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsNullDateOfBirth() {
        var entity = newTrainee();
        entity.setDateOfBirth(null);

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsPastDateOfBirth() {
        var entity = newTrainee();
        entity.setDateOfBirth(LocalDate.now().minusYears(20));

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsCurrentDateOfBirth() {
        var entity = newTrainee();
        entity.setDateOfBirth(LocalDate.now());

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsBlankAddress() {
        var entity = newTrainee();
        entity.setAddress(" ");

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsNullAddress() {
        var entity = newTrainee();
        entity.setAddress(null);

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void acceptsValidAddress() {
        var entity = newTrainee();
        entity.setAddress("Test address");

        assertDoesNotThrow(
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    @Test
    void rejectsInvalidLastName() {
        var entity = newTrainee();
        entity.setLastName("");

        assertThrows(
                ValidationException.class,
                () -> TraineeValidationService.validateForCreation(entity)
        );
    }

    private Trainee newTrainee() {
        Trainee trainee = TestData.trainee();

        trainee.setTraineeId(null);
        trainee.setUserId(null);

        return trainee;
    }
}