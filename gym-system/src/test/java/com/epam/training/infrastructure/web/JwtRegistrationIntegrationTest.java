package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JwtRegistrationIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void traineeCanAccessProfileImmediatelyAfterRegistration() throws Exception {
        var response = call("POST", "/api/trainees", null, Map.of(
                "firstName", "John",
                "lastName", "Smith"
        ), 200);

        var credentials = registration(response);
        var data = body(response);

        String token = data.path("accessToken").asText();

        var profile = body(callWithHeader(
                "GET",
                trainee(credentials),
                "Bearer " + token,
                null,
                200
        ));

        assertEquals("John", profile.path("firstName").asText());
        assertEquals("Smith", profile.path("lastName").asText());
        assertTrue(profile.path("isActive").asBoolean());
        assertFalse(profile.has("password"));
    }

    @Test
    void trainerCanAccessProfileImmediatelyAfterRegistration() throws Exception {
        var response = call("POST", "/api/trainers", null, Map.of(
                "firstName", "Jane",
                "lastName", "Smith",
                "specializationId", 1L
        ), 200);

        var credentials = registration(response);
        var data = body(response);

        String token = data.path("accessToken").asText();

        var profile = body(callWithHeader(
                "GET",
                trainer(credentials),
                "Bearer " + token,
                null,
                200
        ));

        assertEquals("Jane", profile.path("firstName").asText());
        assertEquals("Smith", profile.path("lastName").asText());
        assertEquals(1L, profile.path("specialization").path("trainingTypeId").asLong());
        assertTrue(profile.path("isActive").asBoolean());
        assertFalse(profile.has("password"));
    }

    @Test
    void invalidRegistrationDoesNotReturnAccessToken() throws Exception {
        var response = call("POST", "/api/trainees", null, Map.of(), 400);
        var error = problem(response, 400);

        assertFalse(error.has("accessToken"));
        assertFalse(error.has("password"));

        assertEquals(0L, count("users"));
        assertEquals(0L, count("trainees"));
    }
}