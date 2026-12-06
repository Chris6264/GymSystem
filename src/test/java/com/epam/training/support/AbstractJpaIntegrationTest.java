package com.epam.training.support;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.support.config.JpaIntegrationTestConfig;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.TestInstance;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractJpaIntegrationTest {

    protected AnnotationConfigApplicationContext context;

    protected TrainerDao trainerDao;
    protected TraineeDao traineeDao;
    protected TrainingDao trainingDao;
    protected JdbcTemplate jdbcTemplate;

    @BeforeAll
    protected void setUpContext() {

        context = new AnnotationConfigApplicationContext(
                JpaIntegrationTestConfig.class
        );

        trainerDao = context.getBean(TrainerDao.class);
        traineeDao = context.getBean(TraineeDao.class);
        trainingDao = context.getBean(TrainingDao.class);

        jdbcTemplate = new JdbcTemplate(
                context.getBean(DataSource.class)
        );

        initializeTrainingTypes();
    }

    @BeforeEach
    protected void clearTestData() {
        if (!"gym_system_test".equals(jdbcTemplate.queryForObject("SELECT current_database()", String.class))) {
            throw new IllegalStateException("Refusing to truncate a non-test database");
        }
        jdbcTemplate.execute("""
                TRUNCATE TABLE public.users, public.trainers, public.trainees,
                    public.trainings, public.trainee_trainers RESTART IDENTITY
                """);
    }

    @AfterAll
    protected void closeContext() {

        if (context != null) {
            context.close();
        }
    }

    private void initializeTrainingTypes() {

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
}