package com.epam.training.support.config;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.BeanInitializationException;
import javax.sql.DataSource;
import java.sql.SQLException;

import com.epam.training.infrastructure.config.Config;

import io.github.cdimascio.dotenv.Dotenv;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@Configuration
@Import(Config.class)
public class JpaIntegrationTestConfig {

    // Fail before the EntityManagerFactory uses the DataSource, even if external
    // environment variables override the configuration file.
    @Bean
    public static BeanPostProcessor testDatabaseGuard() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DataSource dataSource) {
                    try (var connection = dataSource.getConnection();
                         var statement = connection.createStatement();
                         var result = statement.executeQuery("SELECT current_database()")) {
                        if (!result.next() || !"gym_system_test".equals(result.getString(1))) {
                            throw new BeanInitializationException("Refusing to use a non-test PostgreSQL database");
                        }
                    } catch (SQLException exception) {
                        throw new BeanInitializationException("Cannot verify test database", exception);
                    }
                }
                return bean;
            }
        };
    }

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