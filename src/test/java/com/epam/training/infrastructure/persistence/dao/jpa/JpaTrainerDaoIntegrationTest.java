package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.config.JpaConfig;
import com.epam.training.support.AbstractJpaIntegrationTest;
import io.github.cdimascio.dotenv.Dotenv;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JpaTrainerDaoIntegrationTest extends AbstractJpaIntegrationTest
{

    private static AnnotationConfigApplicationContext context;
    private static TrainerDao dao;

    @Configuration
    @Import({JpaConfig.class, JpaTrainerDao.class})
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

        dao = context.getBean(TrainerDao.class);

        JdbcTemplate jdbcTemplate = new JdbcTemplate(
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
        Trainer created = dao.create(createTrainer());

        Trainer found = dao.select(created.getTrainerId())
                .orElseThrow();

        assertEquals(created.getTrainerId(), found.getTrainerId());
        assertEquals(created.getUserId(), found.getUserId());
        assertEquals(created.getUserName(), found.getUserName());
    }

    @Test
    void selectReturnsEmptyForMissingTrainer() {
        assertTrue(dao.select(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void updatePersistsChanges() {
        Trainer created = dao.create(createTrainer());

        created.setFirstName("Michael");
        created.setSpecialization(
                new TrainingType(2L, "Strength")
        );

        dao.update(created);

        Trainer updated = dao.select(created.getTrainerId())
                .orElseThrow();

        assertEquals("Michael", updated.getFirstName());
        assertEquals("Strength",
                updated.getSpecialization().getTrainingTypeName());

        assertEquals(created.getUserId(), updated.getUserId());
        assertEquals(created.getTrainerId(), updated.getTrainerId());
    }

    @Test
    void existsByUsernameReturnsTrueForExistingTrainer() {
        Trainer created = dao.create(createTrainer());

        assertTrue(dao.existsByUsername(created.getUserName()));
    }

    @Test
    void existsByUsernameReturnsFalseForMissingTrainer() {
        assertFalse(
                dao.existsByUsername(UUID.randomUUID().toString())
        );
    }

    @Test
    void createRejectsMissingSpecialization() {
        Trainer trainer = createTrainer();

        trainer.setSpecialization(
                new TrainingType(999L, "Unknown")
        );

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> dao.create(trainer)
        );

        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
        assertEquals("Training type not found", ex.getCause().getMessage());

        assertFalse(dao.existsByUsername(trainer.getUserName()));
    }

    @Test
    void updateRejectsMissingTrainer() {
        Trainer trainer = createTrainer();

        trainer.setTrainerId(Long.MAX_VALUE);

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> dao.update(trainer)
        );

        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
        assertEquals("Trainer not found", ex.getCause().getMessage());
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
}