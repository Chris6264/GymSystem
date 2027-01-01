package com.epam.training.infrastructure.monitoring.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymGaugeMetricsTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private SimpleMeterRegistry registry;
    private GymGaugeMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new GymGaugeMetrics(jdbcTemplate);
        metrics.bindTo(registry);
    }

    @AfterEach
    void tearDown() {
        registry.close();
    }

    @Test
    void shouldRegisterAllGauges() {
        assertEquals(5, registry.getMeters().size());
    }

    @Test
    void shouldReturnActiveUsers() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.users WHERE active = true",
                Long.class)).thenReturn(10L);

        assertEquals(10.0, gauge("gym.users", "status", "active"));
    }

    @Test
    void shouldReturnInactiveUsers() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.users WHERE active = false",
                Long.class)).thenReturn(3L);

        assertEquals(3.0, gauge("gym.users", "status", "inactive"));
    }

    @Test
    void shouldReturnTrainerProfiles() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainers",
                Long.class)).thenReturn(5L);

        assertEquals(5.0, gauge("gym.profiles", "profile", "trainer"));
    }

    @Test
    void shouldReturnTraineeProfiles() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainees",
                Long.class)).thenReturn(8L);

        assertEquals(8.0, gauge("gym.profiles", "profile", "trainee"));
    }

    @Test
    void shouldReturnTrainingSessions() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainings",
                Long.class)).thenReturn(20L);

        assertEquals(20.0, gauge("gym.trainings"));
    }

    @Test
    void shouldReflectDatabaseChanges() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.users WHERE active = true",
                Long.class)).thenReturn(10L, 11L, 9L);

        assertEquals(10.0, gauge("gym.users", "status", "active"));
        assertEquals(11.0, gauge("gym.users", "status", "active"));
        assertEquals(9.0, gauge("gym.users", "status", "active"));
    }

    @Test
    void shouldReturnZeroWhenTableIsEmpty() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainings",
                Long.class)).thenReturn(0L);

        assertEquals(0.0, gauge("gym.trainings"));
    }

    @Test
    void shouldReturnNaNWhenDatabaseFails() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainings",
                Long.class)).thenThrow(new DataAccessResourceFailureException("Database unavailable"));

        assertTrue(Double.isNaN(gauge("gym.trainings")));
    }

    @Test
    void shouldReturnNaNWhenQueryReturnsNull() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.trainings",
                Long.class)).thenReturn(null);

        assertTrue(Double.isNaN(gauge("gym.trainings")));
    }

    private double gauge(String name, String... tags) {
        return registry.get(name).tags(tags).gauge().value();
    }
}