package com.epam.training.support;

import com.epam.training.Main;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.junit.jupiter.api.BeforeAll;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.ConfigurableWebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = {Main.class, JpaIntegrationTestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class AbstractRestIntegrationTest extends AbstractJpaIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ConfigurableWebApplicationContext webContext;

    protected final ObjectMapper json = new ObjectMapper();

    @Override
    @BeforeAll
    protected void setUpContext() {
        initializeContext(webContext);
    }

    public record Credentials(String username, String password) {

        public String authorization() {
            return "Basic " + Base64.getEncoder().encodeToString(
                    (username + ":" + password).getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String toString() {
            return "Credentials[username=" + username + ", password=REDACTED]";
        }
    }

    protected MvcResult call(String method, String path, Credentials credentials,
                             Object payload, int expectedStatus) throws Exception {
        return callWithHeader(method, path, credentials == null ? null : credentials.authorization(),
                payload, expectedStatus);
    }

    protected MvcResult callWithHeader(String method, String path, String authorization,
                                       Object payload, int expectedStatus) throws Exception {

        var request = MockMvcRequestBuilders.request(HttpMethod.valueOf(method), URI.create(path));

        if (authorization != null) request.header("Authorization", authorization);

        if (payload != null)
            request.contentType("application/json")
                    .content(payload instanceof String raw ? raw : json.writeValueAsString(payload));

        var result = mvc.perform(request).andReturn();

        assertEquals(expectedStatus, result.getResponse().getStatus(),
                () -> method + " " + path + " returned unexpected status");

        if (path.startsWith("/api/")) {
            assertNotNull(result.getResponse().getHeader("X-Transaction-Id"));
            assertDoesNotThrow(() -> UUID.fromString(result.getResponse().getHeader("X-Transaction-Id")));
            assertNull(MDC.get("transactionId"), "MDC must be removed after each request");
        }

        return result;
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    protected void noBody(MvcResult result) {
        assertEquals(0, result.getResponse().getContentAsByteArray().length);
    }

    protected JsonNode problem(MvcResult result, int status) throws Exception {
        assertNotNull(result.getResponse().getContentType());
        assertTrue(result.getResponse().getContentType().startsWith("application/problem+json"));

        var problem = body(result);

        assertEquals(status, problem.path("status").asInt());
        assertFalse(problem.path("detail").asText().isBlank());

        return problem;
    }

    protected Credentials registerTrainee(String first, String last) throws Exception {
        return registration(call("POST", "/api/trainees", null, Map.of(
                "firstName", first,
                "lastName", last,
                "dateOfBirth", "2000-05-15",
                "address", "Test address"
        ), 200));
    }

    protected Credentials registerTrainer(String first, String last, long specialization) throws Exception {
        return registration(call("POST", "/api/trainers", null, Map.of(
                "firstName", first,
                "lastName", last,
                "specializationId", specialization
        ), 200));
    }

    protected Credentials registration(MvcResult result) throws Exception {
        var data = body(result);

        assertEquals(2, data.size());
        assertTrue(data.hasNonNull("username"));
        assertTrue(data.hasNonNull("password"));
        assertEquals(10, data.path("password").asText().length());
        assertEquals("no-store", result.getResponse().getHeader("Cache-Control"));

        return new Credentials(data.path("username").asText(), data.path("password").asText());
    }

    protected String trainee(Credentials credentials) {
        return "/api/trainees/" + credentials.username();
    }

    protected String trainer(Credentials credentials) {
        return "/api/trainers/" + credentials.username();
    }

    protected long count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM public." + table, Long.class);
    }

    protected Map<String, Object> training(Credentials trainee, Credentials trainer,
                                           String name, String date, long minutes) {
        return Map.of(
                "traineeUsername", trainee.username(),
                "trainerUsername", trainer.username(),
                "trainingName", name,
                "trainingDate", date,
                "trainingDuration", minutes
        );
    }
}