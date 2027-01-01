package com.epam.training.infrastructure.monitoring.health;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConnectionPoolHealthIndicator implements HealthIndicator {

    private final HikariDataSource dataSource;

    @Override
    public @Nullable Health health() {
        try {
            if (dataSource.isClosed()) return unavailable("Connection pool is closed");

            if (!dataSource.isRunning()) return unavailable("Connection pool is not running");

            HikariPoolMXBean pool = dataSource.getHikariPoolMXBean();

            if (pool == null) return unavailable("Connection pool metrics are unavailable");

            return Health.up()
                    .withDetail("poolName", dataSource.getPoolName())
                    .withDetail("activeConnections", pool.getActiveConnections())
                    .withDetail("idleConnections", pool.getIdleConnections())
                    .withDetail("totalConnections", pool.getTotalConnections())
                    .withDetail("maximumPoolSize", dataSource.getMaximumPoolSize())
                    .withDetail("threadsAwaitingConnection", pool.getThreadsAwaitingConnection())
                    .build();
        } catch (RuntimeException exception) {
            log.error("Unable to verify connection pool health", exception);

            return Health.down()
                    .withDetail("reason", "Unable to verify connection pool")
                    .build();
        }
    }

    private Health unavailable(String reason) {
        log.warn("Connection pool is unavailable: {}", reason);
        return Health.down().withDetail("reason", reason).build();
    }
}
