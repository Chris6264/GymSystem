package com.epam.training.infrastructure.monitoring.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GymGaugeMetrics implements MeterBinder {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void bindTo(@NonNull MeterRegistry registry) {
        registerGauge(registry, "gym.users", "Current number of active users",
                "SELECT COUNT(*) FROM public.users WHERE active = true",
                "status", "active");

        registerGauge(registry, "gym.users", "Current number of inactive users",
                "SELECT COUNT(*) FROM public.users WHERE active = false",
                "status", "inactive");

        registerGauge(registry, "gym.profiles", "Current number of trainers profiles",
                "SELECT COUNT(*) FROM public.trainers",
                "profile", "trainer");

        registerGauge(registry, "gym.profiles", "Current number of trainees profiles",
                "SELECT COUNT(*) FROM public.trainees",
                "profile", "trainee");

        registerGauge(registry, "gym.trainings", "Current number of training sessions",
                "SELECT COUNT(*) FROM public.trainings");
    }

    private void registerGauge(MeterRegistry registry, String name, String description, String sql, String... tags) {
        Gauge.builder(name, this, metrics -> metrics.count(sql))
                .description(description)
                .tags(tags)
                .register(registry);
    }

    private double count(String sql) {
        try {
            Long result = jdbcTemplate.queryForObject(sql, Long.class);
            return result != null ? result.doubleValue() : Double.NaN;
        } catch (DataAccessException exception) {
            log.warn("Unable to collect gym gauge metric", exception);
            return Double.NaN;
        }
    }
}