package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.support.fixture.TestDataFactory;
import java.util.Set;
import java.util.stream.Collectors;

import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.support.AbstractJpaIntegrationTest;

import org.junit.jupiter.api.Test;

import com.epam.training.application.exception.ResourceNotFoundException;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JpaTrainerDaoIntegrationTest extends AbstractJpaIntegrationTest
{

    @Test
    void createPersistsTrainerAndUser() {

        Trainer trainer = createTrainer();

        Trainer created = trainerDao.create(trainer);

        assertNotNull(created.getTrainerId());
        assertNotNull(created.getUserId());

        assertEquals(
                trainer.getUserName(),
                created.getUserName()
        );

        assertEquals(
                trainer.getFirstName(),
                created.getFirstName()
        );

        assertEquals(
                "Cardio",
                created.getSpecialization().getTrainingTypeName()
        );

        assertTrue(
                trainerDao.select(created.getTrainerId()).isPresent()
        );
    }

    @Test
    void selectReturnsExistingTrainer() {
        Trainer created = trainerDao.create(createTrainer());

        Trainer found = trainerDao.select(created.getTrainerId())
                .orElseThrow();

        assertEquals(created.getTrainerId(), found.getTrainerId());
        assertEquals(created.getUserId(), found.getUserId());
        assertEquals(created.getUserName(), found.getUserName());
    }

    @Test
    void selectReturnsEmptyForMissingTrainer() {
        assertTrue(trainerDao.select(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void updatePersistsChanges() {
        Trainer created = trainerDao.create(createTrainer());

        created.setFirstName("Michael");
        created.setSpecialization(
                new TrainingType(2L, "Strength")
        );

        trainerDao.update(created);

        Trainer updated = trainerDao.select(created.getTrainerId())
                .orElseThrow();

        assertEquals("Michael", updated.getFirstName());
        assertEquals("Cardio",
                updated.getSpecialization().getTrainingTypeName());

        assertEquals(created.getUserId(), updated.getUserId());
        assertEquals(created.getTrainerId(), updated.getTrainerId());
    }

    @Test
    void existsByUsernameReturnsTrueForExistingTrainer() {
        Trainer created = trainerDao.create(createTrainer());

        assertTrue(trainerDao.existsByUsername(created.getUserName()));
    }

    @Test
    void existsByUsernameReturnsFalseForMissingTrainer() {
        assertFalse(
                trainerDao.existsByUsername(UUID.randomUUID().toString())
        );
    }

    @Test
    void createRejectsMissingSpecialization() {
        Trainer trainer = createTrainer();

        trainer.setSpecialization(
                new TrainingType(999L, "Unknown")
        );

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> trainerDao.create(trainer)
        );

        assertMissingResource(ex);
        assertEquals("Training type not found", missingResourceCause(ex).getMessage());

        assertFalse(trainerDao.existsByUsername(trainer.getUserName()));
    }

    @Test
    void updateRejectsMissingTrainer() {
        Trainer trainer = createTrainer();

        trainer.setTrainerId(Long.MAX_VALUE);

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> trainerDao.update(trainer)
        );

        assertMissingResource(ex);
        assertEquals("Trainer not found", missingResourceCause(ex).getMessage());
    }

    private Trainer createTrainer() {
        return new Trainer(
                null,
                "John",
                "Smith",
                "John.Smith." + UUID.randomUUID(),
                "DemoTrn001",
                true,
                null,
                new TrainingType(1L, "Cardio")
        );
    }

    @Test void selectByUsernameFindsCorrectTrainer() {
        var created=trainerDao.create(TestDataFactory.createTrainer());
        assertEquals(created.getTrainerId(),trainerDao.selectByUsername(created.getUserName()).orElseThrow().getTrainerId());
        assertTrue(trainerDao.selectByUsername("missing").isEmpty());
    }
    @Test void unassignedQueryExcludesOnlyTrainersAssignedToTarget() {
        var a=trainerDao.create(TestDataFactory.createTrainer()); var b=trainerDao.create(TestDataFactory.createTrainer());
        var target=traineeDao.create(TestDataFactory.createTrainee()); var other=traineeDao.create(TestDataFactory.createTrainee());
        traineeDao.updateTrainers(target.getUserName(),Set.of(a.getUserName()));
        traineeDao.updateTrainers(other.getUserName(),Set.of(b.getUserName()));
        assertEquals(Set.of(b.getUserName()),trainerDao.findActiveUnassignedByTraineeUsername(target.getUserName()).stream().map(Trainer::getUserName).collect(Collectors.toSet()));
        traineeDao.updateTrainers(target.getUserName(),Set.of(a.getUserName(),b.getUserName()));
        assertTrue(trainerDao.findActiveUnassignedByTraineeUsername(target.getUserName()).isEmpty());
        traineeDao.updateTrainers(target.getUserName(),Set.of());
        assertEquals(2,trainerDao.findActiveUnassignedByTraineeUsername(target.getUserName()).size());
    }


    private Throwable missingResourceCause(RuntimeException exception) {
        return exception instanceof InvalidDataAccessApiUsageException && exception.getCause()!=null ? exception.getCause() : exception;
    }
    private void assertMissingResource(RuntimeException exception) {
        Throwable cause=missingResourceCause(exception);
        assertTrue(cause instanceof ResourceNotFoundException || cause instanceof IllegalArgumentException, "Expected a missing-resource error, got " + cause.getClass().getName());
    }
}
