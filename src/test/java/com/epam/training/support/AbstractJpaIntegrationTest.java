package com.epam.training.support;

import com.epam.training.Main;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(
        classes = {Main.class, JpaIntegrationTestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/gym_system_test",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=always"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class AbstractJpaIntegrationTest {

    @Autowired
    protected ConfigurableApplicationContext context;

    @Autowired
    protected TrainerDao trainerDao;

    @Autowired
    protected TraineeDao traineeDao;

    @Autowired
    protected TrainingDao trainingDao;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    protected void clearTestData() {
        validateTestDatabase();

        jdbcTemplate.execute("""
            TRUNCATE TABLE public.revoked_tokens,
                public.login_attempts,
                public.users, public.trainers, public.trainees,
                public.trainings, public.trainee_trainers
                RESTART IDENTITY
            """);
    }

    private void validateTestDatabase() {
        String database = jdbcTemplate.queryForObject("SELECT current_database()", String.class);

        if (!"gym_system_test".equals(database))
            throw new IllegalStateException("Refusing to truncate a non-test database");
    }
}