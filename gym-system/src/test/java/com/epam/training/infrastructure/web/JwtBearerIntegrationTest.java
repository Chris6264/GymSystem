package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JwtBearerIntegrationTest extends AbstractRestIntegrationTest {

    private String login(Credentials user) throws Exception {
        var result = call("POST", "/api/auth/login", null,
                Map.of("username", user.username(), "password", user.password()), 200);

        return body(result).path("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void shouldAccessTraineeProfileWithJwt() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        var result = callWithHeader("GET", trainee(user), bearer(token), null, 200);

        var profile = body(result);

        assertEquals("John", profile.path("firstName").asText());
        assertEquals("Smith", profile.path("lastName").asText());
        assertTrue(profile.path("isActive").asBoolean());
        assertFalse(profile.has("password"));
    }

    @Test
    void shouldAccessTrainerProfileWithJwt() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);
        String token = login(user);

        var result = callWithHeader("GET", trainer(user), bearer(token), null, 200);

        var profile = body(result);

        assertEquals("Jane", profile.path("firstName").asText());
        assertEquals("Smith", profile.path("lastName").asText());
        assertEquals(1L, profile.path("specialization").path("trainingTypeId").asLong());
        assertTrue(profile.path("isActive").asBoolean());
        assertFalse(profile.has("password"));
    }

    @Test
    void shouldAccessTrainingTypesWithJwt() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        var result = callWithHeader("GET", "/api/training-types", bearer(token), null, 200);

        assertEquals(3, body(result).size());
    }

    @Test
    void shouldRejectInvalidJwt() throws Exception {
        var result = callWithHeader("GET", "/api/training-types", "Bearer invalid", null, 401);

        assertEquals("Invalid credentials", problem(result, 401).path("detail").asText());
        assertTrue(result.getResponse().getHeader("WWW-Authenticate").startsWith("Bearer"));
    }

    @Test
    void shouldRejectTamperedJwt() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'A' ? 'B' : 'A';

        String tampered = token.substring(0, signatureStart) + replacement + token.substring(signatureStart + 1);

        problem(callWithHeader("GET", "/api/training-types", bearer(tampered), null, 401), 401);
    }

    @Test
    void shouldPreventAccessToAnotherProfile() throws Exception {
        var user = registerTrainee("John", "Smith");
        var other = registerTrainee("Alex", "Smith");

        String token = login(user);

        problem(callWithHeader("GET", trainee(other), bearer(token), null, 403), 403);
    }

    @Test
    void shouldEnforceUserRole() throws Exception {
        var trainee = registerTrainee("John", "Smith");
        var trainer = registerTrainer("Jane", "Smith", 1L);

        String token = login(trainee);

        problem(callWithHeader("GET", trainer(trainer), bearer(token), null, 403), 403);
    }

    @Test
    void shouldRejectJwtAfterAccountDeactivation() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        callWithHeader("PATCH", trainee(user) + "/status", bearer(token), Map.of("isActive", false), 200);

        problem(callWithHeader("GET", trainee(user), bearer(token), null, 401), 401);
    }

    @Test
    void shouldRejectJwtAfterAccountDeletion() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        callWithHeader("DELETE", trainee(user), bearer(token), null, 200);

        problem(callWithHeader("GET", "/api/training-types", bearer(token), null, 401), 401);
    }

    @Test
    void shouldRejectJwtWhenAccountIsTemporarilyLocked() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        var invalid = Map.of("username", user.username(), "password", "IncorrectPassword");

        for (int i = 0; i < 3; i++)
            problem(call("POST", "/api/auth/login", null, invalid, 401), 401);

        problem(callWithHeader("GET", "/api/training-types", bearer(token), null, 401), 401);
    }
}