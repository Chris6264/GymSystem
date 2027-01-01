package com.epam.training.support.config;

import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Arrays;

@TestConfiguration(proxyBeanMethods = false)
public class JpaIntegrationTestConfig {

    @Bean
    public static BeanPostProcessor testDatabaseGuard(Environment environment) {

        if (!Arrays.equals(environment.getActiveProfiles(), new String[]{"test"}))
            throw new IllegalStateException("Integration tests require only the test profile");

        if (!"gym_system_test".equals(environment.getProperty("DB_NAME")))
            throw new IllegalStateException("Integration tests require gym_system_test");

        if (!"create-drop".equals(environment.getProperty("spring.jpa.hibernate.ddl-auto")))
            throw new IllegalStateException("Integration tests require create-drop");

        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {

                if (bean instanceof DataSource dataSource) {
                    try (var connection = dataSource.getConnection();
                         var statement = connection.createStatement();
                         var result = statement.executeQuery("SELECT current_database()")) {

                        if (!result.next() || !"gym_system_test".equals(result.getString(1)))
                            throw new BeanInitializationException("Refusing to use a non-test PostgreSQL database");

                    } catch (SQLException exception) {
                        throw new BeanInitializationException("Cannot verify test database", exception);
                    }
                }

                return bean;
            }
        };
    }
}