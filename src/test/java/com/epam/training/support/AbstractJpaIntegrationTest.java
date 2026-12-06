package com.epam.training.support;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.support.config.JpaIntegrationTestConfig;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.TestInstance;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractJpaIntegrationTest {

    private AnnotationConfigApplicationContext context;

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