package com.epam.training.infrastructure.monitoring.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSchemaHealthIndicator implements HealthIndicator {

    private static final List<String> REQUIRED_TABLES = List.of(
            "users", "trainers", "trainees", "trainings",
            "training_types", "trainee_trainers",
            "login_attempts", "revoked_tokens"
    );

    private static final String SCHEMA_QUERY = """
            SELECT table_name
            FROM information_schema.tables
            WHERE table_schema = 'public'
              AND table_type = 'BASE TABLE'
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        try {
            Set<String> existingTables = new HashSet<>(jdbcTemplate.queryForList(SCHEMA_QUERY, String.class));

            List<String> missingTables = REQUIRED_TABLES.stream()
                    .filter(table -> !existingTables.contains(table))
                    .toList();

            if (missingTables.isEmpty()) {
                return Health.up()
                        .withDetail("requiredTables", REQUIRED_TABLES.size())
                        .withDetail("missingTables", missingTables)
                        .build();
            }

            log.warn("Database schema is incomplete. Missing tables: {}", missingTables);

            return Health.down()
                    .withDetail("requiredTables", REQUIRED_TABLES.size())
                    .withDetail("missingTables", missingTables)
                    .withDetail("reason", "Incomplete database schema")
                    .build();

        } catch (DataAccessException exception) {
            log.error("Unable to verify database schema health", exception);

            return Health.down()
                    .withDetail("reason", "Unable to verify database schema")
                    .build();
        }
    }
}