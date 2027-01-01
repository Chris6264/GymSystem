package com.epam.training.infrastructure.monitoring;

import com.epam.training.Main;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = {Main.class, JpaIntegrationTestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "management.prometheus.metrics.export.enabled=true"
        }
)
class ActuatorIntegrationTest extends AbstractJpaIntegrationTest {

    @LocalManagementPort
    private int managementPort;

    @LocalServerPort
    private int applicationPort;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void shouldExposeHealthEndpoint() throws Exception {
        var response = get(managementPort, "/actuator/health");

        assertEquals(200, response.statusCode());
        assertEquals("UP", json.readTree(response.body()).path("status").asText());
    }

    @Test
    void shouldExposeApplicationInformation() throws Exception {
        var response = get(managementPort, "/actuator/info");

        assertEquals(200, response.statusCode());
        assertEquals("gym-system", json.readTree(response.body()).path("app").path("name").asText());
    }

    @Test
    void shouldExposeApplicationMetrics() throws Exception {
        var response = get(managementPort, "/actuator/metrics");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("jvm.memory.used"));
    }

    @Test
    void shouldExposePrometheusMetrics() throws Exception {
        var response = get(managementPort, "/actuator/prometheus");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("jvm_memory_used_bytes"));
    }

    @Test
    void shouldNotExposeEnvironmentEndpoint() throws Exception {
        assertEquals(404, get(managementPort, "/actuator/env").statusCode());
    }

    @Test
    void shouldNotExposeManagementEndpointsOnApplicationPort() throws Exception {
        assertNotEquals(applicationPort, managementPort);
        assertEquals(404, get(applicationPort, "/actuator/health").statusCode());
    }

    @Test
    void shouldExposeDatabaseSchemaHealthIndicator() throws Exception {
        var response = get(managementPort, "/actuator/health/databaseSchema");

        assertEquals(200, response.statusCode());
        assertEquals("UP", json.readTree(response.body()).path("status").asText());
    }

    @Test
    void shouldExposeConnectionPoolHealthIndicator() throws Exception {
        var response = get(managementPort, "/actuator/health/connectionPool");

        assertEquals(200, response.statusCode());
        assertEquals("UP", json.readTree(response.body()).path("status").asText());
    }

    private HttpResponse<String> get(int port, String path) throws Exception {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(10))
                    .GET().build();

            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}