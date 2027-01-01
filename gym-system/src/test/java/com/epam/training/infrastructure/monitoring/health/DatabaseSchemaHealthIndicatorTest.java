package com.epam.training.infrastructure.monitoring.health;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseSchemaHealthIndicatorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private DatabaseSchemaHealthIndicator healthIndicator;

    @Test
    void shouldReturnUpWhenAllRequiredTablesExist() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("users", "trainers", "trainees",
                        "trainings", "training_types", "trainee_trainers","login_attempts", "revoked_tokens"));

        var health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(8, health.getDetails().get("requiredTables"));
        assertEquals(List.of(), health.getDetails().get("missingTables"));
    }

    @Test
    void shouldReturnUpWhenAdditionalTablesExist() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of("users", "trainers", "trainees",
                        "trainings", "training_types", "trainee_trainers", "audit_logs","login_attempts", "revoked_tokens"));

        assertEquals(Status.UP, healthIndicator.health().getStatus());
    }

    @Test
    void shouldReturnDownWhenRequiredTablesAreMissing() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of(
                        "users", "trainers", "trainees",
                        "training_types", "login_attempts", "revoked_tokens"
                ));

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(8, health.getDetails().get("requiredTables"));

        assertEquals(List.of("trainings", "trainee_trainers"),
                health.getDetails().get("missingTables"));

        assertEquals("Incomplete database schema",
                health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenSchemaIsEmpty() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class))).thenReturn(List.of());

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(8, ((List<?>) health.getDetails().get("missingTables")).size());
    }

    @Test
    void shouldReturnDownWhenDatabaseAccessFails() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenThrow(new DataAccessResourceFailureException("Database unavailable"));

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Unable to verify database schema", health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenSecurityTablesAreMissing() {
        when(jdbcTemplate.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of(
                        "users", "trainers", "trainees", "trainings",
                        "training_types", "trainee_trainers"
                ));

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());

        assertEquals(List.of("login_attempts", "revoked_tokens"),
                health.getDetails().get("missingTables"));
    }
}