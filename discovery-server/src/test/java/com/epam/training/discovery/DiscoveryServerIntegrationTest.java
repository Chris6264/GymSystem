package com.epam.training.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1"
)
class DiscoveryServerIntegrationTest {

    private static final String APPLICATION = "/eureka/apps/TEST-SERVICE";
    private static final String INSTANCE = APPLICATION + "/test-instance";

    @LocalServerPort
    private int port;

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .build();

        try (var client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void shouldExposeHealthyDiscoveryServer() throws Exception {
        var response = request("GET", "/actuator/health", null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"UP\""));
    }

    @Test
    void shouldExposeServiceRegistry() throws Exception {
        var response = request("GET", "/eureka/apps", null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"applications\""));
    }

    @Test
    void shouldRegisterRenewAndDeregisterInstance() throws Exception {
        String payload = """
                {
                    "instance": {
                        "instanceId": "test-instance",
                        "app": "TEST-SERVICE",
                        "hostName": "localhost",
                        "ipAddr": "127.0.0.1",
                        "status": "UP",
                        "port": {
                            "$": 18080,
                            "@enabled": "true"
                        },
                        "dataCenterInfo": {
                            "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                            "name": "MyOwn"
                        },
                        "vipAddress": "test-service"
                    }
                }
                """;

        assertEquals(204, request("POST", APPLICATION, payload).statusCode());

        try {
            var registered = request("GET", INSTANCE, null);

            assertEquals(200, registered.statusCode());
            assertTrue(registered.body().contains("test-instance"));

            assertEquals(200, request("PUT", INSTANCE, null).statusCode());
        } finally {
            assertEquals(200, request("DELETE", INSTANCE, null).statusCode());
        }

        assertEquals(404, request("GET", INSTANCE, null).statusCode());
    }

    @Test
    void shouldRejectHeartbeatForUnknownInstance() throws Exception {
        var response = request("PUT", APPLICATION + "/unknown-instance", null);

        assertEquals(404, response.statusCode());
    }
}