package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import java.time.Duration;
import java.util.List;
import static com.epam.training.support.fixture.TestDataFactory.createTrainee;
import static com.epam.training.support.fixture.TestDataFactory.createTrainer;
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
        assertEquals(training.getTraineeId(), created.getTraineeId());
        assertEquals(training.getTrainerId(), created.getTrainerId());
        assertEquals(training.getTrainingName(), created.getTrainingName());
        assertEquals(training.getTrainingDate(), created.getTrainingDate());
        assertEquals(training.getTrainingDuration(), created.getTrainingDuration());
        assertEquals(training.getTrainingType().getTrainingTypeId(), created.getTrainingType().getTrainingTypeId());
        assertTrue(trainingDao.select(created.getTrainingId()).isPresent());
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

        assertTrue(traineeDao.select(created.getTraineeId()).isPresent());
        assertTrue(trainerDao.select(created.getTrainerId()).isPresent());
    }

    @Test
    void selectReturnsExistingTraining() {
        Training created = trainingDao.create(createTraining());
        Training found = trainingDao.select(created.getTrainingId()).orElseThrow();

        assertEquals(created.getTrainingId(), found.getTrainingId());
        assertEquals(created.getTraineeId(), found.getTraineeId());
        assertEquals(created.getTrainerId(), found.getTrainerId());
        assertEquals(created.getTrainingName(), found.getTrainingName());
        assertEquals(created.getTrainingDate(), found.getTrainingDate());
        assertEquals(created.getTrainingDuration(), found.getTrainingDuration());
        assertEquals(created.getTrainingType().getTrainingTypeId(), found.getTrainingType().getTrainingTypeId());
        assertEquals(created.getTrainingType().getTrainingTypeName(), found.getTrainingType().getTrainingTypeName());
    }

    @Test
    void selectReturnsEmptyForMissingTraining() {
        assertTrue(trainingDao.select(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void createRejectsMissingTrainee() {
        Training training = createTraining();
        training.setTraineeId(Long.MAX_VALUE);

        long trainingsBefore = countTrainings();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> trainingDao.create(training));

        assertMissingResource(ex);
        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void createRejectsMissingTrainer() {
        Training training = createTraining();
        training.setTrainerId(Long.MAX_VALUE);

        long trainingsBefore = countTrainings();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> trainingDao.create(training));

        assertMissingResource(ex);
        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void createRejectsMissingTrainingType() {
        Training training = createTraining();
        training.setTrainingType(new TrainingType(999L, "Unknown"));

        long trainingsBefore = countTrainings();

        RuntimeException ex = assertThrows(RuntimeException.class, () -> trainingDao.create(training));

        assertMissingResource(ex);
        assertEquals(trainingsBefore, countTrainings());
    }

    @Test
    void durationIsStoredAsSeconds() {
        Training training = createTraining();
        training.setTrainingDuration(Duration.ofMinutes(90));

        Training created = trainingDao.create(training);

        Long storedDuration = jdbcTemplate.queryForObject("""
                SELECT training_duration
                FROM public.trainings
                WHERE training_id = ?
                """, Long.class, created.getTrainingId());

        assertEquals(5400L, storedDuration);
    }

    @Test
    void durationIsRestoredCorrectly() {
        Training created = trainingDao.create(createTraining());

        jdbcTemplate.update("""
                UPDATE public.trainings
                SET training_duration = ?
                WHERE training_id = ?
                """, 2700L, created.getTrainingId());

        Training found = trainingDao.select(created.getTrainingId()).orElseThrow();

        assertEquals(Duration.ofMinutes(45), found.getTrainingDuration());
    }

    @Test
    void traineeSearchCombinesFiltersAndScopesOwner() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());
        var other = traineeDao.create(TestDataFactory.createTrainee());
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var matching = trainingDao.create(
                TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId())
        );

        var excludedDate = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        excludedDate.setTrainingDate(matching.getTrainingDate().minusDays(1));
        trainingDao.create(excludedDate);

        var excludedType = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        excludedType.setTrainingType(new TrainingType(2L, "Strength"));
        trainingDao.create(excludedType);

        trainingDao.create(
                TestDataFactory.createTraining(other.getTraineeId(), trainer.getTrainerId())
        );

        var criteria = new TraineeTrainingCriteria(
                matching.getTrainingDate(),
                matching.getTrainingDate(),
                "dAvId wIl",
                1L
        );

        List<TrainingSummary> result = trainingDao.findByTraineeUsername(trainee.getUserName(), criteria);

        assertEquals(1, result.size());
        assertEquals(matching.getTrainingName(), result.getFirst().trainingName());
    }

    @Test
    void trainerSearchScopesOwnerAndFiltersTraineeName() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());

        var otherData = TestDataFactory.createTrainee();
        otherData.setFirstName("Alice");
        var other = traineeDao.create(otherData);

        var trainer = trainerDao.create(TestDataFactory.createTrainer());
        var otherTrainer = trainerDao.create(TestDataFactory.createTrainer());

        var matching = trainingDao.create(
                TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId())
        );

        trainingDao.create(
                TestDataFactory.createTraining(other.getTraineeId(), trainer.getTrainerId())
        );

        trainingDao.create(
                TestDataFactory.createTraining(trainee.getTraineeId(), otherTrainer.getTrainerId())
        );

        var criteria = new TrainerTrainingCriteria(
                matching.getTrainingDate(),
                matching.getTrainingDate(),
                "JOHN sm"
        );

        List<TrainingSummary> result = trainingDao.findByTrainerUsername(trainer.getUserName(), criteria);

        assertEquals(1, result.size());
        assertEquals(matching.getTrainingName(), result.getFirst().trainingName());
    }

    @Test
    void searchesWithoutFiltersSortByDateAndIdDescending() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var firstData = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        firstData.setTrainingName("First");
        var first = trainingDao.create(firstData);

        var secondData = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        secondData.setTrainingName("Second");
        var second = trainingDao.create(secondData);

        var olderData = TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
        olderData.setTrainingName("Older");
        olderData.setTrainingDate(first.getTrainingDate().minusDays(1));
        var older = trainingDao.create(olderData);

        var expected = List.of(
                second.getTrainingName(),
                first.getTrainingName(),
                older.getTrainingName()
        );

        var traineeCriteria = new TraineeTrainingCriteria(null, null, null, null);
        var trainerCriteria = new TrainerTrainingCriteria(null, null, null);

        var traineeResults = trainingDao.findByTraineeUsername(trainee.getUserName(), traineeCriteria)
                .stream().map(TrainingSummary::trainingName).toList();

        var trainerResults = trainingDao.findByTrainerUsername(trainer.getUserName(), trainerCriteria)
                .stream().map(TrainingSummary::trainingName).toList();

        assertEquals(expected, traineeResults);
        assertEquals(expected, trainerResults);
    }

    @Test
    void wildcardCharactersAreLiteralAndMissingOwnerReturnsEmpty() {
        var trainee = traineeDao.create(TestDataFactory.createTrainee());
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        trainingDao.create(
                TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId())
        );

        var traineeCriteria = new TraineeTrainingCriteria(null, null, "%", null);
        var trainerCriteria = new TrainerTrainingCriteria(null, null, "_");
        var emptyCriteria = new TrainerTrainingCriteria(null, null, null);

        assertTrue(trainingDao.findByTraineeUsername(trainee.getUserName(), traineeCriteria).isEmpty());
        assertTrue(trainingDao.findByTrainerUsername(trainer.getUserName(), trainerCriteria).isEmpty());
        assertTrue(trainingDao.findByTrainerUsername("missing", emptyCriteria).isEmpty());
    }

    private Training createTraining() {
        Trainee trainee = traineeDao.create(createTrainee());
        Trainer trainer = trainerDao.create(createTrainer());

        return TestDataFactory.createTraining(trainee.getTraineeId(), trainer.getTrainerId());
    }

    private long countUsers() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM public.users", Long.class);
    }

    private long countTrainers() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM public.trainers", Long.class);
    }

    private long countTrainees() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM public.trainees", Long.class);
    }

    private long countTrainingTypes() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM public.training_types", Long.class);
    }

    private long countTrainings() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM public.trainings", Long.class);
    }

    private Throwable missingResourceCause(RuntimeException exception) {
        return exception instanceof InvalidDataAccessApiUsageException && exception.getCause() != null
                ? exception.getCause()
                : exception;
    }

    private void assertMissingResource(RuntimeException exception) {
        Throwable cause = missingResourceCause(exception);

        assertTrue(
                cause instanceof ResourceNotFoundException || cause instanceof IllegalArgumentException,
                "Expected a missing-resource error, got " + cause.getClass().getName()
        );
    }
}