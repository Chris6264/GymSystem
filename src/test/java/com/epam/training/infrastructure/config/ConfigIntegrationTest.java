package com.epam.training.infrastructure.config;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.transaction.PlatformTransactionManager;
import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ConfigIntegrationTest {
    @Test
    void contextLoadsPersistenceAndFacadeAndSeedsCatalogIdempotently() {
        // Unlike the DAO fixtures, this test does not seed training_types manually.
        try (var context = new AnnotationConfigApplicationContext(JpaIntegrationTestConfig.class)) {
            assertNotNull(context.getBean(GymFacade.class));
            assertNotNull(context.getBean(UserDao.class));
            assertNotNull(context.getBean(EntityManagerFactory.class));
            assertNotNull(context.getBean(PlatformTransactionManager.class));
            var jdbc = new JdbcTemplate(context.getBean(DataSource.class));
            assertEquals("gym_system_test", jdbc.queryForObject("SELECT current_database()", String.class));
            var before = jdbc.queryForList("SELECT training_type_id FROM training_types ORDER BY training_type_id", Long.class);
            assertEquals(List.of(1L, 2L, 3L), before);
            context.getBean(DataSourceInitializer.class).afterPropertiesSet();
            assertEquals(before, jdbc.queryForList("SELECT training_type_id FROM training_types ORDER BY training_type_id", Long.class));
        }
    }
}
