package com.epam.training.infrastructure.web.server;
import com.epam.training.support.AbstractJpaIntegrationTest;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class EmbeddedTomcatIntegrationTest extends AbstractJpaIntegrationTest {
    @Test void realTomcatStartsOnRandomPortRegistersFilterAndServesApiAndSwagger() throws Exception {
        var server=new EmbeddedTomcatServer(context,0);
        try {
            server.start(); var tomcat=(Tomcat)ReflectionTestUtils.getField(server,"tomcat"); assertNotNull(tomcat);
            int port=tomcat.getConnector().getLocalPort(); assertTrue(port>0); String base="http://localhost:"+port;
            try(var client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
                var registration=client.send(HttpRequest.newBuilder(URI.create(base+"/api/trainees")).timeout(Duration.ofSeconds(15))
                        .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString("{\"firstName\":\"Tomcat\",\"lastName\":\"Test\"}")).build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,registration.statusCode()); var user=new ObjectMapper().readTree(registration.body());
                String credentials=user.path("username").asText()+":"+user.path("password").asText(); String authorization="Basic "+Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
                var catalog=client.send(HttpRequest.newBuilder(URI.create(base+"/api/training-types")).timeout(Duration.ofSeconds(15)).header("Authorization",authorization).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,catalog.statusCode()); String id=catalog.headers().firstValue("X-Transaction-Id").orElseThrow(); assertDoesNotThrow(()->UUID.fromString(id));
                var unauthorized=client.send(HttpRequest.newBuilder(URI.create(base+"/api/training-types")).timeout(Duration.ofSeconds(15)).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(401,unauthorized.statusCode()); assertNotEquals(id,unauthorized.headers().firstValue("X-Transaction-Id").orElseThrow());
                var docs=client.send(HttpRequest.newBuilder(URI.create(base+"/v3/api-docs")).timeout(Duration.ofSeconds(20)).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,docs.statusCode()); assertTrue(new ObjectMapper().readTree(docs.body()).has("paths"));
                var swagger=client.send(HttpRequest.newBuilder(URI.create(base+"/swagger-ui/index.html")).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,swagger.statusCode()); assertTrue(swagger.body().contains("swagger-ui"));
            }
        } finally { server.stop(); }
    }
}
