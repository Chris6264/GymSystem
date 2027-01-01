package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.support.fixture.TestDataFactory;
import java.util.Set;
import java.util.stream.Collectors;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.support.AbstractJpaIntegrationTest;

import org.junit.jupiter.api.Test;

import com.epam.training.application.exception.ResourceNotFoundException;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JpaTraineeDaoIntegrationTest extends AbstractJpaIntegrationTest {

    @Test
    void createPersistsTraineeAndUser() {

        Trainee trainee = createTrainee();

        Trainee created = traineeDao.create(trainee);

        assertNotNull(created.getTraineeId());
        assertNotNull(created.getUserId());

        assertEquals(trainee.getUserName(), created.getUserName());
        assertEquals(trainee.getFirstName(), created.getFirstName());
        assertEquals(trainee.getDateOfBirth(), created.getDateOfBirth());
        assertEquals(trainee.getAddress(), created.getAddress());

        assertEquals(1L, countUsers(created.getUserId()));
        assertTrue(traineeDao.select(created.getTraineeId()).isPresent());
    }

    @Test
    void selectReturnsExistingTrainee() {

        Trainee created = traineeDao.create(createTrainee());

        Trainee found = traineeDao.select(created.getTraineeId())
                .orElseThrow();

        assertEquals(created.getTraineeId(), found.getTraineeId());
        assertEquals(created.getUserId(), found.getUserId());
        assertEquals(created.getUserName(), found.getUserName());
    }

    @Test
    void selectReturnsEmptyForMissingTrainee() {

        assertTrue(
                traineeDao.select(Long.MAX_VALUE).isEmpty()
        );
    }

    @Test
    void updatePersistsChanges() {

        Trainee created = traineeDao.create(createTrainee());

        created.setFirstName("Michael");
        created.setAddress("New address");
        created.setDateOfBirth(LocalDate.of(2001, 5, 20));

        traineeDao.update(created);

        Trainee updated = traineeDao.select(created.getTraineeId())
                .orElseThrow();

        assertEquals("Michael", updated.getFirstName());
        assertEquals("New address", updated.getAddress());
        assertEquals(
                LocalDate.of(2001, 5, 20),
                updated.getDateOfBirth()
        );

        assertEquals(created.getUserId(), updated.getUserId());
        assertEquals(created.getTraineeId(), updated.getTraineeId());
    }

    @Test
    void existsByUsernameReturnsTrue() {

        Trainee created = traineeDao.create(createTrainee());

        assertTrue(
                traineeDao.existsByUsername(created.getUserName())
        );
    }

    @Test
    void existsByUsernameReturnsFalse() {

        assertFalse(
                traineeDao.existsByUsername(
                        UUID.randomUUID().toString()
                )
        );
    }

    @Test
    void updateRejectsMissingTrainee() {
        Trainee trainee = createTrainee();

        trainee.setTraineeId(Long.MAX_VALUE);

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> traineeDao.update(trainee)
        );

        assertMissingResource(ex);
        assertEquals("Trainee not found", missingResourceCause(ex).getMessage());
    }


    @Test
    void deleteRemovesTraineeAndUser() {

        Trainee created = traineeDao.create(createTrainee());

        traineeDao.delete(created.getTraineeId());

        assertTrue(
                traineeDao.select(created.getTraineeId()).isEmpty()
        );

        assertFalse(
                traineeDao.existsByUsername(created.getUserName())
        );

        assertEquals(0L, countUsers(created.getUserId()));
    }

    @Test
    void deleteRejectsMissingTrainee() {
        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> traineeDao.delete(Long.MAX_VALUE)
        );

        assertMissingResource(ex);
        assertEquals("Trainee not found", missingResourceCause(ex).getMessage());
    }

    @Test
    void deleteCascadesAssociatedTrainings() {

        Trainee trainee = traineeDao.create(createTrainee());
        Trainer trainer = trainerDao.create(createTrainer());

        insertTraining(
                trainee.getTraineeId(),
                trainer.getTrainerId()
        );

        insertTraining(
                trainee.getTraineeId(),
                trainer.getTrainerId()
        );

        assertEquals(
                2L,
                countTrainings(trainee.getTraineeId())
        );

        traineeDao.delete(trainee.getTraineeId());

        assertEquals(
                0L,
                countTrainings(trainee.getTraineeId())
        );

        assertEquals(0L, countUsers(trainee.getUserId()));

        assertTrue(
                trainerDao.select(trainer.getTrainerId()).isPresent()
        );
    }

    @Test
    void deletePreservesAssignedTrainers() {

        Trainee trainee = traineeDao.create(createTrainee());

        Trainer firstTrainer = trainerDao.create(createTrainer());
        Trainer secondTrainer = trainerDao.create(createTrainer());

        assignTrainer(
                trainee.getTraineeId(),
                firstTrainer.getTrainerId()
        );

        assignTrainer(
                trainee.getTraineeId(),
                secondTrainer.getTrainerId()
        );

        assertEquals(
                2L,
                countAssignments(trainee.getTraineeId())
        );

        traineeDao.delete(trainee.getTraineeId());

        assertEquals(
                0L,
                countAssignments(trainee.getTraineeId())
        );

        assertTrue(
                trainerDao.select(firstTrainer.getTrainerId())
                        .isPresent()
        );

        assertTrue(
                trainerDao.select(secondTrainer.getTrainerId())
                        .isPresent()
        );

        assertEquals(1L, countUsers(firstTrainer.getUserId()));
        assertEquals(1L, countUsers(secondTrainer.getUserId()));
    }

    @Test
    void deletePreservesUnrelatedTrainings() {

        Trainee firstTrainee = traineeDao.create(createTrainee());
        Trainee secondTrainee = traineeDao.create(createTrainee());

        Trainer trainer = trainerDao.create(createTrainer());

        insertTraining(
                firstTrainee.getTraineeId(),
                trainer.getTrainerId()
        );

        insertTraining(
                secondTrainee.getTraineeId(),
                trainer.getTrainerId()
        );

        assertEquals(
                1L,
                countTrainings(firstTrainee.getTraineeId())
        );

        assertEquals(
                1L,
                countTrainings(secondTrainee.getTraineeId())
        );

        traineeDao.delete(firstTrainee.getTraineeId());

        assertEquals(
                0L,
                countTrainings(firstTrainee.getTraineeId())
        );

        assertEquals(
                1L,
                countTrainings(secondTrainee.getTraineeId())
        );

        assertTrue(
                traineeDao.select(secondTrainee.getTraineeId())
                        .isPresent()
        );

        assertTrue(
                trainerDao.select(trainer.getTrainerId())
                        .isPresent()
        );

        assertEquals(1L, countUsers(secondTrainee.getUserId()));
    }

    // Test data factories

    private Trainee createTrainee() {

        return new Trainee(
                null,
                "John",
                "Smith",
                "John.Smith." + UUID.randomUUID(),
                "DemoTre001",
                true,
                null,
                LocalDate.of(2000, 1, 15),
                "Test address"
        );
    }

    private Trainer createTrainer() {

        return new Trainer(
                null,
                "David",
                "Wilson",
                "David.Wilson." + UUID.randomUUID(),
                "DemoTrn001",
                true,
                null,
                new TrainingType(1L, "Cardio")
        );
    }

    // Database helpers

    private void insertTraining(Long traineeId, Long trainerId) {

        jdbcTemplate.update("""
                INSERT INTO public.trainings (
                    trainee_id,
                    trainer_id,
                    training_name,
                    training_type_id,
                    training_date,
                    training_duration
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                traineeId,
                trainerId,
                "Integration Test Training",
                1L,
                LocalDate.of(2026, 12, 1),
                3600L
        );
    }

    private void assignTrainer(Long traineeId, Long trainerId) {

        jdbcTemplate.update("""
                INSERT INTO public.trainee_trainers (
                    trainee_id,
                    trainer_id
                )
                VALUES (?, ?)
                """,
                traineeId,
                trainerId
        );
    }

    private Long countUsers(Long userId) {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM public.users
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );
    }

    private Long countTrainings(Long traineeId) {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM public.trainings
                WHERE trainee_id = ?
                """,
                Long.class,
                traineeId
        );
    }

    private Long countAssignments(Long traineeId) {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM public.trainee_trainers
                WHERE trainee_id = ?
                """,
                Long.class,
                traineeId
        );
    }

    @Test void selectByUsernameFindsCorrectTrainee() {
        var created=traineeDao.create(TestDataFactory.createTrainee());
        assertEquals(created.getTraineeId(),traineeDao.selectByUsername(created.getUserName()).orElseThrow().getTraineeId());
        assertTrue(traineeDao.selectByUsername("missing").isEmpty());
    }
    @Test void assignmentReplacementPreservesOtherProfilesAndHistory() {
        var a=trainerDao.create(TestDataFactory.createTrainer()); var b=trainerDao.create(TestDataFactory.createTrainer()); var c=trainerDao.create(TestDataFactory.createTrainer());
        var target=traineeDao.create(TestDataFactory.createTrainee()); var other=traineeDao.create(TestDataFactory.createTrainee());
        var history=trainingDao.create(TestDataFactory.createTraining(target.getTraineeId(),b.getTrainerId()));
        traineeDao.updateTrainers(target.getUserName(),Set.of(a.getUserName(),b.getUserName()));
        traineeDao.updateTrainers(other.getUserName(),Set.of(b.getUserName()));
        Set<String> replacement=Set.of(a.getUserName(),c.getUserName());
        assertEquals(replacement,traineeDao.updateTrainers(target.getUserName(),replacement).stream().map(Trainer::getUserName).collect(Collectors.toSet()));
        traineeDao.updateTrainers(target.getUserName(),replacement);
        assertEquals(Set.of(a.getTrainerId(),c.getTrainerId()),assignedIds(target.getTraineeId()));
        assertEquals(Set.of(b.getTrainerId()),assignedIds(other.getTraineeId()));
        assertTrue(trainingDao.select(history.getTrainingId()).isPresent()); assertTrue(trainerDao.select(b.getTrainerId()).isPresent());
        assertTrue(traineeDao.updateTrainers(target.getUserName(),Set.of()).isEmpty());
        assertTrue(assignedIds(target.getTraineeId()).isEmpty()); assertEquals(Set.of(b.getTrainerId()),assignedIds(other.getTraineeId()));
    }
    @Test void missingTrainerRollsBackEntireReplacement() {
        var a=trainerDao.create(TestDataFactory.createTrainer()); var b=trainerDao.create(TestDataFactory.createTrainer()); var trainee=traineeDao.create(TestDataFactory.createTrainee());
        traineeDao.updateTrainers(trainee.getUserName(),Set.of(a.getUserName()));
        assertMissingResource(assertThrows(RuntimeException.class,()->traineeDao.updateTrainers(trainee.getUserName(),Set.of(b.getUserName(),"missing.trainer"))));
        assertEquals(Set.of(a.getTrainerId()),assignedIds(trainee.getTraineeId()));
    }
    private Set<Long> assignedIds(Long traineeId) {
        return Set.copyOf(jdbcTemplate.queryForList("SELECT trainer_id FROM trainee_trainers WHERE trainee_id = ?",Long.class,traineeId));
    }


    private Throwable missingResourceCause(RuntimeException exception) {
        return exception instanceof InvalidDataAccessApiUsageException && exception.getCause()!=null ? exception.getCause() : exception;
    }
    private void assertMissingResource(RuntimeException exception) {
        Throwable cause=missingResourceCause(exception);
        assertTrue(cause instanceof ResourceNotFoundException || cause instanceof IllegalArgumentException, "Expected a missing-resource error, got " + cause.getClass().getName());
    }
}
