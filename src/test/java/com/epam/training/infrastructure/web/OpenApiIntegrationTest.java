package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static java.util.Map.entry;

class OpenApiIntegrationTest extends AbstractRestIntegrationTest {

    private static final Set<String> HTTP_METHODS = Set.of(
            "get", "post", "put", "patch", "delete",
            "head", "options", "trace"
    );

    @Test
    void allNineteenOperationsAreGeneratedWithoutDocumentationEndpoints() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));
        var paths = document.path("paths");

        assertTrue(paths.isObject());

        Map<String, Set<String>> expected = Map.ofEntries(
                entry("/api/auth/login", Set.of("post")),
                entry("/api/auth/logout", Set.of("post")),
                entry("/api/auth/reactivate", Set.of("post")),
                entry("/api/auth/password", Set.of("put")),
                entry("/api/trainees", Set.of("post")),
                entry("/api/trainees/{username}", Set.of("get", "put", "delete")),
                entry("/api/trainees/{username}/status", Set.of("patch")),
                entry("/api/trainees/{username}/unassigned-trainers", Set.of("get")),
                entry("/api/trainees/{username}/trainers", Set.of("put")),
                entry("/api/trainees/{username}/trainings", Set.of("get")),
                entry("/api/trainers", Set.of("post")),
                entry("/api/trainers/{username}", Set.of("get", "put")),
                entry("/api/trainers/{username}/status", Set.of("patch")),
                entry("/api/trainers/{username}/trainings", Set.of("get")),
                entry("/api/trainings", Set.of("post")),
                entry("/api/training-types", Set.of("get"))
        );

        Map<String, Set<String>> actual = new HashMap<>();

        for (var path : paths.properties()) {
            Set<String> operations = new HashSet<>();

            for (var operation : path.getValue().properties()) {
                if (HTTP_METHODS.contains(operation.getKey()))
                    operations.add(operation.getKey());
            }

            actual.put(path.getKey(), operations);
        }

        assertEquals(expected, actual);
        assertEquals(19, actual.values().stream().mapToInt(Set::size).sum());

        assertFalse(paths.has("/v3/api-docs"));
        assertFalse(paths.has("/swagger-ui.html"));
        assertFalse(paths.has("/actuator/health"));

        assertTrue(actual.keySet().stream().allMatch(path -> path.startsWith("/api/")));
    }

    @Test
    void onlyBearerAuthenticationSchemeIsDocumented() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));
        var schemes = document.path("components").path("securitySchemes");

        assertEquals(1, schemes.size());
        assertFalse(schemes.has("basicAuth"));

        var bearer = schemes.path("bearerAuth");

        assertEquals("http", bearer.path("type").asText());
        assertEquals("bearer", bearer.path("scheme").asText());
        assertEquals("JWT", bearer.path("bearerFormat").asText());
    }

    @Test
    void loginOperationIsDocumented() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));
        var login = document.path("paths").path("/api/auth/login");

        assertFalse(login.has("get"));

        var jwtLogin = login.path("post");

        assertFalse(jwtLogin.isMissingNode());

        assertTrue(jwtLogin.path("responses").has("200"));
        assertTrue(jwtLogin.path("responses").has("400"));
        assertTrue(jwtLogin.path("responses").has("401"));

        assertTrue(jwtLogin.path("requestBody")
                .path("content").has("application/json"));

        assertTrue(jwtLogin.path("responses").path("200")
                .path("content").has("application/json"));
    }

    @Test
    void logoutOperationIsDocumented() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));
        var logoutPath = document.path("paths").path("/api/auth/logout");

        assertFalse(logoutPath.has("get"));

        var logout = logoutPath.path("post");

        assertFalse(logout.isMissingNode());
        assertFalse(logout.has("requestBody"));

        var responses = logout.path("responses");

        assertTrue(responses.has("200"));
        assertTrue(responses.has("401"));
        assertTrue(responses.has("500"));

        var security = logout.path("security");

        assertTrue(security.isArray());
        assertEquals(1, security.size());
        assertEquals(1, security.get(0).size());
        assertTrue(security.get(0).has("bearerAuth"));
    }

    @Test
    void reactivationOperationIsDocumented() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));
        var reactivate = document.path("paths")
                .path("/api/auth/reactivate").path("post");

        assertFalse(reactivate.isMissingNode());

        assertTrue(reactivate.path("requestBody")
                .path("content").has("application/json"));

        var responses = reactivate.path("responses");

        assertTrue(responses.has("200"));
        assertTrue(responses.has("400"));
        assertTrue(responses.has("401"));
        assertTrue(responses.has("409"));
    }

    @Test
    void swaggerDocumentationIsPubliclyAccessible() throws Exception {
        call("GET", "/v3/api-docs", null, null, 200);
        call("GET", "/swagger-ui/index.html", null, null, 200);
    }

    @Test
    void protectedOperationsRequireBearerAuthentication() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));

        Set<String> publicOperations = Set.of(
                "post /api/auth/login",
                "post /api/auth/reactivate",
                "post /api/trainees",
                "post /api/trainers"
        );

        for (var path : document.path("paths").properties()) {
            for (var operation : path.getValue().properties()) {
                if (!HTTP_METHODS.contains(operation.getKey())) continue;

                String endpoint = operation.getKey() + " " + path.getKey();

                var security = operation.getValue().path("security");

                if (security.isMissingNode())
                    security = document.path("security");

                if (publicOperations.contains(endpoint)) {
                    assertTrue(security.isMissingNode() || security.isEmpty(),
                            endpoint + " should not require a JWT");
                } else {
                    assertTrue(security.isArray(), endpoint);
                    assertEquals(1, security.size(), endpoint);
                    assertEquals(1, security.get(0).size(), endpoint);
                    assertTrue(security.get(0).has("bearerAuth"), endpoint);
                }
            }
        }
    }

    @Test
    void unauthorizedResponseDocumentsBearerChallenge() throws Exception {
        var document = body(call("GET", "/v3/api-docs", null, null, 200));

        var challenge = document.path("components")
                .path("responses")
                .path("Unauthorized")
                .path("headers")
                .path("WWW-Authenticate");

        assertFalse(challenge.isMissingNode());

        assertEquals("HTTP Bearer authentication challenge",
                challenge.path("description").asText());
    }
}