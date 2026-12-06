package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.config.JpaConfig;
import com.epam.training.support.AbstractJpaIntegrationTest;
import io.github.cdimascio.dotenv.Dotenv;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JpaTraineeDaoIntegrationTest extends AbstractJpaIntegrationTest {

    private static AnnotationConfigApplicationContext context;
    private static TraineeDao traineeDao;
    private static TrainerDao trainerDao;
    private static JdbcTemplate jdbcTemplate;

    @Configuration
    @Import({
            JpaConfig.class,
            JpaTraineeDao.class,
            JpaTrainerDao.class
    })
    static class TestConfig {

        @Bean
        @Primary
        public Dotenv testDotenv() {

            Dotenv dotenv = Dotenv.configure()
                    .filename(".env.test")
                    .load();

            if (!"gym_system_test".equals(dotenv.get("DB_NAME"))) {
                throw new IllegalStateException(
                        "Integration tests require gym_system_test"
                );
            }

            return dotenv;
        }
    }

    @BeforeAll
    static void setUp() {

        context = new AnnotationConfigApplicationContext(
                TestConfig.class
        );

        traineeDao = context.getBean(TraineeDao.class);
        trainerDao = context.getBean(TrainerDao.class);

        jdbcTemplate = new JdbcTemplate(
                context.getBean(DataSource.class)
        );

        jdbcTemplate.update("""
                INSERT INTO public.training_types (
                    training_type_id,
                    training_type_name
                )
                VALUES (1, 'Cardio'),
                       (2, 'Strength'),
                       (3, 'Yoga')
                ON CONFLICT (training_type_id) DO NOTHING
                """);
    }

    @AfterAll
    static void tearDown() {

        if (context != null) {
            context.close();
        }
    }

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

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> traineeDao.update(trainee)
        );

        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
        assertEquals("Trainee not found", ex.getCause().getMessage());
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
        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> traineeDao.delete(Long.MAX_VALUE)
        );

        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
        assertEquals("Trainee not found", ex.getCause().getMessage());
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
}