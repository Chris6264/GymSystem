package com.epam.training.support.config;

import com.epam.training.infrastructure.config.JpaConfig;
import com.epam.training.infrastructure.persistence.dao.jpa.JpaTrainerDao;
import com.epam.training.infrastructure.persistence.dao.jpa.JpaTraineeDao;
import com.epam.training.infrastructure.persistence.dao.jpa.JpaTrainingDao;

import io.github.cdimascio.dotenv.Dotenv;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@Configuration
@Import({
        JpaConfig.class,
        JpaTrainerDao.class,
        JpaTraineeDao.class,
        JpaTrainingDao.class
})
public class JpaIntegrationTestConfig {

    @Bean
    @Primary
    public Dotenv testDotenv() {

        Dotenv dotenv = Dotenv.configure()
                .filename(".env.test")
                .load();

        validateTestEnvironment(dotenv);

        return dotenv;
    }

    private void validateTestEnvironment(Dotenv dotenv) {

        if (!"gym_system_test".equals(dotenv.get("DB_NAME"))) {
            throw new IllegalStateException(
                    "Integration tests require gym_system_test"
            );
        }

        if (!"create-drop".equals(
                dotenv.get("HIBERNATE_DDL_AUTO"))) {

            throw new IllegalStateException(
                    "Integration tests require create-drop"
            );
        }
    }
}