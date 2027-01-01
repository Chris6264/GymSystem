package com.epam.training.support;

import com.epam.training.Main;
import com.epam.training.support.config.JpaIntegrationTestConfig;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.ConfigurableWebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = {Main.class, JpaIntegrationTestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
public abstract class AbstractRestIntegrationTest extends AbstractJpaIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ConfigurableWebApplicationContext webContext;

    protected final ObjectMapper json = new ObjectMapper();

    public record Credentials(String username, String password, String accessToken) {

        public Credentials(String username, String password) {
            this(username, password, null);
        }

        public String authorization() {
            if (accessToken == null || accessToken.isBlank())
                throw new IllegalStateException("Credentials do not contain an access token");

            return "Bearer " + accessToken;
        }

        @Override
        public String toString() {
            return "Credentials[username=" + username + ", password=REDACTED, accessToken=REDACTED]";
        }
    }

    protected MvcResult call(String method, String path, Credentials credentials,
                             Object payload, int expectedStatus) throws Exception {

        if (credentials != null && credentials.accessToken() == null)
            credentials = loginCredentials(credentials);

        return callWithHeader(method, path,
                credentials == null ? null : credentials.authorization(),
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

        assertEquals(5, data.size());

        assertTrue(data.hasNonNull("username"));
        assertTrue(data.hasNonNull("password"));
        assertTrue(data.hasNonNull("accessToken"));
        assertTrue(data.hasNonNull("tokenType"));
        assertTrue(data.hasNonNull("expiresIn"));

        assertEquals(10, data.path("password").asText().length());
        assertFalse(data.path("accessToken").asText().isBlank());
        assertEquals("Bearer", data.path("tokenType").asText());
        assertTrue(data.path("expiresIn").asLong() > 0);

        assertEquals("no-store", result.getResponse().getHeader("Cache-Control"));

        return new Credentials(
                data.path("username").asText(),
                data.path("password").asText(),
                data.path("accessToken").asText()
        );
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

    protected Credentials loginCredentials(Credentials credentials) throws Exception {
        var response = callWithHeader("POST", "/api/auth/login", null, Map.of(
                "username", credentials.username(),
                "password", credentials.password()
        ), 200);

        var data = body(response);

        assertTrue(data.hasNonNull("accessToken"));
        assertFalse(data.path("accessToken").asText().isBlank());
        assertEquals("Bearer", data.path("tokenType").asText());

        return new Credentials(
                credentials.username(),
                credentials.password(),
                data.path("accessToken").asText()
        );
    }
}