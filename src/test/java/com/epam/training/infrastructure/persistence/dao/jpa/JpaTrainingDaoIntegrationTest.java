package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import java.util.List;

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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test void traineeSearchCombinesFiltersAndScopesOwner() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());
        var other = traineeDao.create(TestDataFactory.createTrainee());
        var trainer = trainerDao.create(TestDataFactory.createTrainer());
        var matching = trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId()));
        var excludedDate = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        excludedDate.setTrainingDate(matching.getTrainingDate().minusDays(1)); trainingDao.create(excludedDate);
        var excludedType = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        excludedType.setTrainingType(new TrainingType(2L,"Strength")); trainingDao.create(excludedType);
        trainingDao.create(TestDataFactory.createTraining(other.getTraineeId(),trainer.getTrainerId()));
        var c = new TraineeTrainingCriteria(matching.getTrainingDate(),matching.getTrainingDate(),"dAvId wIl",1L);
        assertEquals(List.of(matching.getTrainingId()),trainingDao.findByTraineeUsername(trainee.getUserName(),c).stream().map(Training::getTrainingId).toList());
    }
    @Test void trainerSearchScopesOwnerAndFiltersTraineeName() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());
        var otherData = TestDataFactory.createTrainee(); otherData.setFirstName("Alice"); var other = traineeDao.create(otherData);
        var trainer = trainerDao.create(TestDataFactory.createTrainer()); var otherTrainer = trainerDao.create(TestDataFactory.createTrainer());
        var matching = trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(),trainer.getTrainerId()));
        trainingDao.create(TestDataFactory.createTraining(other.getTraineeId(),trainer.getTrainerId()));
        trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(),otherTrainer.getTrainerId()));
        var c = new TrainerTrainingCriteria(matching.getTrainingDate(),matching.getTrainingDate(),"JOHN sm");
        assertEquals(List.of(matching.getTrainingId()),trainingDao.findByTrainerUsername(trainer.getUserName(),c).stream().map(Training::getTrainingId).toList());
    }
    @Test void searchesWithoutFiltersSortByDateAndIdDescending() {
        var trainee=traineeDao.create(TestDataFactory.createTrainee()); var trainer=trainerDao.create(TestDataFactory.createTrainer());
        var first=trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(),trainer.getTrainerId()));
        var second=trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(),trainer.getTrainerId()));
        var older=TestDataFactory.createTraining(trainee.getTraineeId(),trainer.getTrainerId()); older.setTrainingDate(first.getTrainingDate().minusDays(1)); older=trainingDao.create(older);
        var expected=List.of(second.getTrainingId(),first.getTrainingId(),older.getTrainingId());
        assertEquals(expected,trainingDao.findByTraineeUsername(trainee.getUserName(),new TraineeTrainingCriteria(null,null,null,null)).stream().map(Training::getTrainingId).toList());
        assertEquals(expected,trainingDao.findByTrainerUsername(trainer.getUserName(),new TrainerTrainingCriteria(null,null,null)).stream().map(Training::getTrainingId).toList());
    }
    @Test void wildcardCharactersAreLiteralAndMissingOwnerReturnsEmpty() {
        var trainee=traineeDao.create(TestDataFactory.createTrainee()); var trainer=trainerDao.create(TestDataFactory.createTrainer());
        trainingDao.create(TestDataFactory.createTraining(trainee.getTraineeId(),trainer.getTrainerId()));
        assertTrue(trainingDao.findByTraineeUsername(trainee.getUserName(),new TraineeTrainingCriteria(null,null,"%",null)).isEmpty());
        assertTrue(trainingDao.findByTrainerUsername(trainer.getUserName(),new TrainerTrainingCriteria(null,null,"_")).isEmpty());
        assertTrue(trainingDao.findByTrainerUsername("missing",new TrainerTrainingCriteria(null,null,null)).isEmpty());
    }

}
