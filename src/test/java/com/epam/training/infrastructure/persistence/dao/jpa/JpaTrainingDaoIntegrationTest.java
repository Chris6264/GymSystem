package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;

import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import java.time.Duration;

import static com.epam.training.support.fixture.TestDataFactory.createTrainee;
import static com.epam.training.support.fixture.TestDataFactory.createTrainer;
import static org.junit.jupiter.api.Assertions.*;

class JpaTrainingDaoIntegrationTest extends AbstractJpaIntegrationTest {

    @Test
    void createPersistsTraining() {

        Training training = createTraining();

        Training created = trainingDao.create(training);

        assertNotNull(created.getTrainingId());

        assertEquals(
                training.getTraineeId(),
                created.getTraineeId()
        );

        assertEquals(
                training.getTrainerId(),
                created.getTrainerId()
        );

        assertEquals(
                training.getTrainingName(),
                created.getTrainingName()
        );

        assertEquals(
                training.getTrainingDate(),
                created.getTrainingDate()
        );

        assertEquals(
                training.getTrainingDuration(),
                created.getTrainingDuration()
        );

        assertEquals(
                training.getTrainingType().getTrainingTypeId(),
                created.getTrainingType().getTrainingTypeId()
        );

        assertTrue(
                trainingDao.select(created.getTrainingId()).isPresent()
        );
    }

    @Test
    void createPreservesExistingReferences() {

        Training training = createTraining();

        long usersBefore = countUsers();
        long trainersBefore = countTrainers();
        long traineesBefore = countTrainees();
        long typesBefore = countTrainingTypes();
        long trainingsBefore = countTrainings();

        Training created = trainingDao.create(training);

        assertEquals(usersBefore, countUsers());
        assertEquals(trainersBefore, countTrainers());
        assertEquals(traineesBefore, countTrainees());
        assertEquals(typesBefore, countTrainingTypes());
        assertEquals(trainingsBefore + 1, countTrainings());

        assertTrue(
                traineeDao.select(created.getTraineeId()).isPresent()
        );

        assertTrue(
                trainerDao.select(created.getTrainerId()).isPresent()
        );
    }

    @Test
    void selectReturnsExistingTraining() {

        Training created = trainingDao.create(createTraining());

        Training found = trainingDao
                .select(created.getTrainingId())
                .orElseThrow();

        assertEquals(
                created.getTrainingId(),
                found.getTrainingId()
        );

        assertEquals(
                created.getTraineeId(),
                found.getTraineeId()
        );

        assertEquals(
                created.getTrainerId(),
                found.getTrainerId()
        );

        assertEquals(
                created.getTrainingName(),
                found.getTrainingName()
        );

        assertEquals(
                created.getTrainingDate(),
                found.getTrainingDate()
        );

        assertEquals(
                created.getTrainingDuration(),
                found.getTrainingDuration()
        );

        assertEquals(
                created.getTrainingType().getTrainingTypeId(),
                found.getTrainingType().getTrainingTypeId()
        );

        assertEquals(
                created.getTrainingType().getTrainingTypeName(),
                found.getTrainingType().getTrainingTypeName()
        );
    }

    @Test
    void selectReturnsEmptyForMissingTraining() {

        assertTrue(
                trainingDao.select(Long.MAX_VALUE).isEmpty()
        );
    }

    @Test
    void createRejectsMissingTrainee() {

        Training training = createTraining();

        training.setTraineeId(Long.MAX_VALUE);

        long trainingsBefore = countTrainings();

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> trainingDao.create(training)
        );

        assertInstanceOf(
                IllegalArgumentException.class,
                ex.getCause()
        );

        assertTrue(
                ex.getCause().getMessage()
                        .startsWith("TraineeEntity not found")
        );

        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void createRejectsMissingTrainer() {

        Training training = createTraining();

        training.setTrainerId(Long.MAX_VALUE);

        long trainingsBefore = countTrainings();

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> trainingDao.create(training)
        );

        assertInstanceOf(
                IllegalArgumentException.class,
                ex.getCause()
        );

        assertTrue(
                ex.getCause().getMessage()
                        .startsWith("TrainerEntity not found")
        );

        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void createRejectsMissingTrainingType() {

        Training training = createTraining();

        training.setTrainingType(
                new TrainingType(999L, "Unknown")
        );

        long trainingsBefore = countTrainings();

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> trainingDao.create(training)
        );

        assertInstanceOf(
                IllegalArgumentException.class,
                ex.getCause()
        );

        assertTrue(
                ex.getCause().getMessage()
                        .startsWith("TrainingTypeEntity not found")
        );

        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void durationIsStoredAsSeconds() {

        Training training = createTraining();

        training.setTrainingDuration(
                Duration.ofMinutes(90)
        );

        Training created = trainingDao.create(training);

        Long storedDuration = jdbcTemplate.queryForObject("""
                SELECT training_duration
                FROM public.trainings
                WHERE training_id = ?
                """,
                Long.class,
                created.getTrainingId()
        );

        assertEquals(5400L, storedDuration);
    }

    @Test
    void durationIsRestoredCorrectly() {

        Training created = trainingDao.create(createTraining());

        jdbcTemplate.update("""
                UPDATE public.trainings
                SET training_duration = ?
                WHERE training_id = ?
                """,
                2700L,
                created.getTrainingId()
        );

        Training found = trainingDao
                .select(created.getTrainingId())
                .orElseThrow();

        assertEquals(
                Duration.ofMinutes(45),
                found.getTrainingDuration()
        );
    }

    // Test data factory

    private Training createTraining() {

        Trainee trainee = traineeDao.create(createTrainee());
        Trainer trainer = trainerDao.create(createTrainer());

        return TestDataFactory.createTraining(
                trainee.getTraineeId(),
                trainer.getTrainerId()
        );
    }

    // Database helpers

    private long countUsers() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.users",
                Long.class
        );
    }

    private long countTrainers() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainers",
                Long.class
        );
    }

    private long countTrainees() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainees",
                Long.class
        );
    }

    private long countTrainingTypes() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.training_types",
                Long.class
        );
    }

    private long countTrainings() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainings",
                Long.class
        );
    }
}