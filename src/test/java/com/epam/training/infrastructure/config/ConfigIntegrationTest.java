package com.epam.training.infrastructure.config;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.init.DataSourceScriptDatabaseInitializer;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigIntegrationTest extends AbstractJpaIntegrationTest {

    @Test
    void shouldLoadPersistenceAndFacade() {
        assertNotNull(context.getBean(GymFacade.class));
        assertNotNull(context.getBean(UserDao.class));
        assertNotNull(context.getBean(DataSource.class));
        assertNotNull(context.getBean(EntityManagerFactory.class));
        assertNotNull(context.getBean(PlatformTransactionManager.class));
    }

    @Test
    void shouldConnectToTestDatabase() {
        assertEquals("gym_system_test", jdbcTemplate.queryForObject("SELECT current_database()", String.class));
    }

    @Test
    void shouldInitializeTrainingTypesOnStartup() {
        assertEquals(List.of(1L, 2L, 3L), getTrainingTypeIds());
    }

    @Test
    void shouldSeedCatalogIdempotently() {
        var before = getTrainingTypeIds();

        assertEquals(List.of(1L, 2L, 3L), before);

        var initializer = context.getBean(DataSourceScriptDatabaseInitializer.class);

        assertTrue(initializer.initializeDatabase());
        assertEquals(before, getTrainingTypeIds());
    }

    private List<Long> getTrainingTypeIds() {
        return jdbcTemplate.queryForList("SELECT training_type_id FROM training_types ORDER BY training_type_id", Long.class);
    }
}