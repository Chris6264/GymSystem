package com.epam.training.infrastructure.monitoring.health;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Status;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConnectionPoolHealthIndicatorTest {

    @Mock
    private HikariDataSource dataSource;

    @Mock
    private HikariPoolMXBean pool;

    @InjectMocks
    private ConnectionPoolHealthIndicator healthIndicator;

    private void configureRunningPool() {
        when(dataSource.isRunning()).thenReturn(true);
        when(dataSource.getPoolName()).thenReturn("GymSystemTestPool");
        when(dataSource.getHikariPoolMXBean()).thenReturn(pool);
        when(dataSource.getMaximumPoolSize()).thenReturn(10);
    }

    @Test
    void shouldReturnUpWhenPoolIsRunning() {
        configureRunningPool();

        when(pool.getActiveConnections()).thenReturn(3);
        when(pool.getIdleConnections()).thenReturn(2);
        when(pool.getTotalConnections()).thenReturn(5);

        var health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals("GymSystemTestPool", health.getDetails().get("poolName"));
        assertEquals(3, health.getDetails().get("activeConnections"));
        assertEquals(2, health.getDetails().get("idleConnections"));
        assertEquals(5, health.getDetails().get("totalConnections"));
        assertEquals(10, health.getDetails().get("maximumPoolSize"));
        assertEquals(0, health.getDetails().get("threadsAwaitingConnection"));
    }

    @Test
    void shouldReturnUpWhenPoolIsTemporarilySaturated() {
        configureRunningPool();

        when(pool.getActiveConnections()).thenReturn(10);
        when(pool.getTotalConnections()).thenReturn(10);
        when(pool.getThreadsAwaitingConnection()).thenReturn(3);

        var health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(3, health.getDetails().get("threadsAwaitingConnection"));
    }

    @Test
    void shouldReturnDownWhenPoolIsClosed() {
        when(dataSource.isClosed()).thenReturn(true);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Connection pool is closed", health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenPoolIsNotRunning() {
        when(dataSource.isRunning()).thenReturn(false);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Connection pool is not running", health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenPoolMetricsAreUnavailable() {
        when(dataSource.isRunning()).thenReturn(true);
        when(dataSource.getHikariPoolMXBean()).thenReturn(null);

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Connection pool metrics are unavailable", health.getDetails().get("reason"));
    }

    @Test
    void shouldReturnDownWhenHealthCheckFails() {
        when(dataSource.isRunning()).thenThrow(new IllegalStateException("Pool error"));

        var health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("Unable to verify connection pool", health.getDetails().get("reason"));
    }
}