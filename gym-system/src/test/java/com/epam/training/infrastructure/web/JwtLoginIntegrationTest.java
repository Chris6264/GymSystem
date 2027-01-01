package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JwtLoginIntegrationTest extends AbstractRestIntegrationTest {

    @Autowired
    private JwtDecoder jwtDecoder;

    private Map<String, String> loginBody(Credentials user) {
        return Map.of("username", user.username(), "password", user.password());
    }

    @Test
    void shouldReturnJwtForValidCredentials() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        var result = call("POST", "/api/auth/login", null, loginBody(user), 200);
        var response = body(result);

        assertTrue(response.hasNonNull("accessToken"));
        assertEquals("Bearer", response.path("tokenType").asText());
        assertEquals(900L, response.path("expiresIn").asLong());
        assertEquals("no-store", result.getResponse().getHeader("Cache-Control"));

        var jwt = jwtDecoder.decode(response.path("accessToken").asText());

        assertEquals(user.username(), jwt.getClaimAsString("username"));
        assertEquals("TRAINER", jwt.getClaimAsString("role"));
    }

    @Test
    void shouldReturnJwtForTrainee() throws Exception {
        var user = registerTrainee("John", "Smith");

        var response = body(call("POST", "/api/auth/login", null, loginBody(user), 200));

        var jwt = jwtDecoder.decode(response.path("accessToken").asText());

        assertEquals(user.username(), jwt.getClaimAsString("username"));
        assertEquals("TRAINEE", jwt.getClaimAsString("role"));
    }

    @Test
    void shouldRejectInvalidCredentials() throws Exception {
        var user = registerTrainee("John", "Smith");

        var result = call("POST", "/api/auth/login", null,
                Map.of("username", user.username(), "password", "InvalidPassword"), 401);

        assertEquals("Invalid credentials", problem(result, 401).path("detail").asText());
        assertFalse(body(result).has("accessToken"));
    }

    @Test
    void shouldRejectMissingCredentials() throws Exception {
        problem(call("POST", "/api/auth/login", null, Map.of(), 400), 400);
    }

    @Test
    void shouldPreventTokenIssuanceWhenAccountIsLocked() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        var invalid = Map.of("username", user.username(), "password", "InvalidPassword");

        for (int i = 0; i < 3; i++)
            problem(call("POST", "/api/auth/login", null, invalid, 401), 401);

        var result = call("POST", "/api/auth/login", null, loginBody(user), 401);

        assertFalse(body(result).has("accessToken"));
    }

    @Test
    void shouldPreventTokenIssuanceForInactiveUser() throws Exception {
        var user = registerTrainee("John", "Smith");

        call("PATCH", trainee(user) + "/status", user, Map.of("isActive", false), 200);

        var result = call("POST", "/api/auth/login", null, loginBody(user), 401);

        assertFalse(body(result).has("accessToken"));
    }
}