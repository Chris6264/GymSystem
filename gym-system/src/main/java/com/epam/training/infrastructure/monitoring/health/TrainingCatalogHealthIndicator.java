package com.epam.training.infrastructure.monitoring.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TrainingCatalogHealthIndicator implements HealthIndicator {

    private static final long REQUIRED_TYPES = 3;

    private static final String CATALOG_QUERY = """
            SELECT COUNT(*) FROM public.training_types
            WHERE (training_type_id = 1 AND training_type_name = 'Cardio')
               OR (training_type_id = 2 AND training_type_name = 'Strength')
               OR (training_type_id = 3 AND training_type_name = 'Yoga')
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        try {
            Long count = jdbcTemplate.queryForObject(CATALOG_QUERY, Long.class);
            long availableTypes = count != null ? count : 0;

            if (availableTypes == REQUIRED_TYPES)
                return Health.up()
                        .withDetail("availableRequiredTypes", availableTypes)
                        .withDetail("requiredTypes", REQUIRED_TYPES)
                        .build();

            log.warn("Training catalog is incomplete. Available: {}, required: {}", availableTypes, REQUIRED_TYPES);

            return Health.down()
                    .withDetail("availableRequiredTypes", availableTypes)
                    .withDetail("requiredTypes", REQUIRED_TYPES)
                    .withDetail("reason", "Incomplete training catalog")
                    .build();

        } catch (DataAccessException exception) {
            log.error("Unable to verify training catalog health", exception);

            return Health.down()
                    .withDetail("reason", "Unable to verify training catalog")
                    .build();
        }
    }
}