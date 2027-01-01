package com.epam.training.infrastructure.monitoring.health;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingCatalogHealthIndicatorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private TrainingCatalogHealthIndicator healthIndicator;

    @Test
    void shouldReturnUpWhenCatalogIsComplete() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class))).thenReturn(3L);

        var health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(3L, health.getDetails().get("availableRequiredTypes"));
        assertEquals(3L, health.getDetails().get("requiredTypes"));
    }

    @Test
    void shouldReturnDownWhenCatalogIsIncomplete() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class))).thenReturn(2L);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(2L, health.getDetails().get("availableRequiredTypes"));
        assertEquals("Incomplete training catalog", health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenCatalogIsEmpty() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class))).thenReturn(0L);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(0L, health.getDetails().get("availableRequiredTypes"));
    }

    @Test
    void shouldReturnDownWhenQueryReturnsNull() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class))).thenReturn(null);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(0L, health.getDetails().get("availableRequiredTypes"));
    }

    @Test
    void shouldReturnDownWhenDatabaseAccessFails() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class)))
                .thenThrow(new DataAccessResourceFailureException("Database unavailable"));

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Unable to verify training catalog", health.getDetails().get("reason"));
    }
}