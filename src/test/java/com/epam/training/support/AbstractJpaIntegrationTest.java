package com.epam.training.support;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractJpaIntegrationTest {

    protected ConfigurableApplicationContext context;

    protected TrainerDao trainerDao;
    protected TraineeDao traineeDao;
    protected TrainingDao trainingDao;
    protected JdbcTemplate jdbcTemplate;

    private boolean ownsContext;

    @BeforeAll
    protected void setUpContext() {
        context = new AnnotationConfigApplicationContext(JpaIntegrationTestConfig.class);
        ownsContext = true;
        initializeContext(context);
    }

    protected void initializeContext(ConfigurableApplicationContext context) {
        this.context = context;

        trainerDao = context.getBean(TrainerDao.class);
        traineeDao = context.getBean(TraineeDao.class);
        trainingDao = context.getBean(TrainingDao.class);
        jdbcTemplate = new JdbcTemplate(context.getBean(DataSource.class));

        validateTestDatabase();
        initializeTrainingTypes();
    }

    @BeforeEach
    protected void clearTestData() {
        validateTestDatabase();

        jdbcTemplate.execute("""
                TRUNCATE TABLE public.users, public.trainers, public.trainees,
                    public.trainings, public.trainee_trainers RESTART IDENTITY
                """);
    }

    @AfterAll
    protected void closeContext() {
        if (ownsContext && context != null) context.close();
    }

    private void validateTestDatabase() {
        String database = jdbcTemplate.queryForObject("SELECT current_database()", String.class);

        if (!"gym_system_test".equals(database))
            throw new IllegalStateException("Refusing to modify a non-test database");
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