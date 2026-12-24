package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class RestRegistrationAuthenticationIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void traineeRegistrationOptionalFieldsAndGlobalUsernameUniqueness() throws Exception {
        var first = registration(call("POST", "/api/trainees", null,
                Map.of("firstName", "Alex", "lastName", "Smith"), 200));

        var second = registerTrainer("Alex", "Smith", 1L);
        var third = registerTrainee("Alex", "Smith");

        assertEquals("Alex.Smith", first.username());
        assertEquals("Alex.Smith1", second.username());
        assertEquals("Alex.Smith2", third.username());

        assertEquals(3L, count("users"));
        assertEquals(2L, count("trainees"));
        assertEquals(1L, count("trainers"));

        var profile = body(call("GET", trainee(first), first, null, 200));

        assertTrue(profile.path("dateOfBirth").isNull() || profile.path("dateOfBirth").isMissingNode());
        assertTrue(profile.path("address").isNull() || profile.path("address").isMissingNode());
        assertTrue(profile.path("isActive").asBoolean());

        var stored = context.getBean(UserDao.class).selectByUsername(first.username()).orElseThrow();

        assertNotEquals(first.password(), stored.password());
        assertTrue(stored.password().startsWith("$2"));
    }

    @Test
    void trainerRegistrationPersistsSpecialization() throws Exception {
        var user = registerTrainer("Daniel", "Smith", 2L);
        var profile = body(call("GET", trainer(user), user, null, 200));

        assertEquals(2L, profile.path("specialization").path("trainingTypeId").asLong());
        assertEquals("Strength", profile.path("specialization").path("trainingTypeName").asText());
        assertEquals(0, profile.path("trainees").size());
    }

    @Test
    void traineeRegistrationRejectsRequiredFieldsAndFutureDate() throws Exception {
        var invalid = problem(call("POST", "/api/trainees", null, Map.of(), 400), 400);

        assertTrue(invalid.path("errors").has("firstName"));
        assertTrue(invalid.path("errors").has("lastName"));

        problem(call("POST", "/api/trainees", null,
                Map.of("firstName", "A", "lastName", "B", "dateOfBirth", "2999-01-01"), 400), 400);

        problem(call("POST", "/api/trainees", null,
                Map.of("firstName", "A", "lastName", "B", "address", " "), 400), 400);

        problem(call("POST", "/api/trainees", null,
                Map.of("firstName", "A".repeat(101), "lastName", "B"), 400), 400);

        assertEquals(0L, count("users"));
    }

    @Test
    void trainerRegistrationRejectsInvalidAndMissingSpecialization() throws Exception {
        problem(call("POST", "/api/trainers", null,
                Map.of("firstName", "A", "lastName", "B"), 400), 400);

        problem(call("POST", "/api/trainers", null,
                Map.of("firstName", "A", "lastName", "B", "specializationId", 0), 400), 400);

        problem(call("POST", "/api/trainers", null,
                Map.of("firstName", "A", "lastName", "B", "specializationId", 999999), 404), 404);

        assertEquals(0L, count("users"));
    }

    @Test
    void malformedJsonReturnsProblemWithoutEchoingBody() throws Exception {
        var result = call("POST", "/api/trainees", null,
                "{\"password\":\"SECRET_MALFORMED\"", 400);

        assertEquals("Malformed JSON or invalid request body", problem(result, 400).path("detail").asText());
        assertFalse(result.getResponse().getContentAsString().contains("SECRET_MALFORMED"));
    }

    @Test
    void validCredentialsAuthenticateBothRoles() throws Exception {
        var trainee = registerTrainee("John", "Smith");
        var trainer = registerTrainer("Jane", "Smith", 1L);

        for (var user : new Credentials[]{trainee, trainer}) {
            var response = login(user.username(), user.password(), 200);
            var data = body(response);

            assertTrue(data.hasNonNull("accessToken"));
            assertFalse(data.path("accessToken").asText().isBlank());
            assertEquals("Bearer", data.path("tokenType").asText());
            assertTrue(data.path("expiresIn").asLong() > 0);
            assertEquals("no-store", response.getResponse().getHeader("Cache-Control"));

            String path = user.equals(trainee) ? trainee(user) : trainer(user);

            callWithHeader("GET", path,
                    "Bearer " + data.path("accessToken").asText(), null, 200);
        }
    }

    @Test
    void invalidBearerTokenReturns401() throws Exception {
        var user = registerTrainee("John", "Smith");

        var result = callWithHeader("GET", trainee(user), "Bearer invalid", null, 401);

        assertEquals("Invalid credentials", problem(result, 401).path("detail").asText());

        var challenge = result.getResponse().getHeader("WWW-Authenticate");

        assertNotNull(challenge);
        assertTrue(challenge.startsWith("Bearer"));
        assertTrue(challenge.contains("invalid_token"));
    }

    @Test
    void passwordChangeInvalidatesOldPasswordAndStoresOnlyHash() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);
        String replacement = "NewSecretPass123!";

        noBody(call("PUT", "/api/auth/password", user, Map.of(
                "currentPassword", user.password(),
                "newPassword", replacement
        ), 200));

        problem(login(user.username(), user.password(), 401), 401);

        var authenticated = loginCredentials(
                new Credentials(user.username(), replacement));

        call("GET", trainer(authenticated), authenticated, null, 200);

        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username()).orElseThrow();

        assertNotEquals(replacement, stored.password());
        assertTrue(stored.password().startsWith("$2"));
    }

    @Test
    void passwordChangeRejectsInvalidAndSamePasswordWithoutMutation() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (String password : new String[]{"", "short", user.password(), "é".repeat(37)})
            problem(call("PUT", "/api/auth/password", user,
                    Map.of(
                            "currentPassword", user.password(),
                            "newPassword", password
                    ), 400), 400);

        problem(call("PUT", "/api/auth/password", user, Map.of(), 400), 400);

        problem(call("PUT", "/api/auth/password", user,
                Map.of("newPassword", "Replacement123"), 400), 400);

        problem(call("PUT", "/api/auth/password", null,
                Map.of(
                        "currentPassword", user.password(),
                        "newPassword", "Replacement123"
                ), 401), 401);

        login(user.username(), user.password(), 200);

        call("GET", trainee(user), user, null, 200);    }

    @Test
    void passwordsAndAccessTokensNeverAppearInRequestLogs() throws Exception {
        try (var logs = new LogCapture(Logger.ROOT_LOGGER_NAME)) {
            var user = registerTrainee("John", "Smith");

            String next = "LOG_SECRET_Replacement123";
            String wrong = "LOG_SECRET_Wrong123";

            noBody(call("PUT", "/api/auth/password", user, Map.of(
                    "currentPassword", user.password(),
                    "newPassword", next
            ), 200));

            problem(login(user.username(), wrong, 401), 401);

            var authenticated = loginCredentials(
                    new Credentials(user.username(), next));

            call("GET", trainee(authenticated), authenticated, null, 200);

            String messages = logs.messages();

            for (String secret : new String[]{
                    user.password(),
                    next,
                    wrong,
                    user.accessToken(),
                    authenticated.accessToken(),
                    user.authorization(),
                    authenticated.authorization()
            }) {
                assertFalse(messages.contains(secret),
                        "Credentials and access tokens must never be written to logs");
            }

            assertTrue(messages.contains("ChangePasswordRequest"));
            assertTrue(messages.contains("RegistrationResponse"));
            assertTrue(messages.contains("Invalid credentials"));
        }
    }

    @Test
    void wrongPasswordAndUnknownUserAreIndistinguishable() throws Exception {
        var user = registerTrainee("John", "Smith");

        var wrong = login(user.username(), "IncorrectPassword", 401);
        var unknown = login("Nobody.Unknown", "IncorrectPassword", 401);

        assertEquals(problem(wrong, 401).path("detail"),
                problem(unknown, 401).path("detail"));

        assertEquals(wrong.getResponse().getHeader("WWW-Authenticate"),
                unknown.getResponse().getHeader("WWW-Authenticate"));
    }

    @Test
    void missingBearerTokenReturns401() throws Exception {
        var user = registerTrainee("John", "Smith");

        var result = call("GET", trainee(user), null, null, 401);

        problem(result, 401);

        var challenge = result.getResponse().getHeader("WWW-Authenticate");

        assertNotNull(challenge);
        assertTrue(challenge.startsWith("Bearer"));
    }

    @Test
    void loginRejectsMissingCredentials() throws Exception {
        var result = problem(call("POST", "/api/auth/login", null, Map.of(), 400), 400);

        assertTrue(result.path("errors").has("username"));
        assertTrue(result.path("errors").has("password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Basic !!!", "Basic dXNlcjo=", "Basic YWJj"})
    void unsupportedBasicAuthenticationReturns401(String header) throws Exception {
        var user = registerTrainee("John", "Smith");

        var result = callWithHeader("GET", trainee(user), header, null, 401);

        assertEquals("Invalid credentials", problem(result, 401).path("detail").asText());

        var challenge = result.getResponse().getHeader("WWW-Authenticate");

        assertNotNull(challenge);
        assertTrue(challenge.startsWith("Bearer"));
    }


    private MvcResult login(String username, String password, int expectedStatus) throws Exception {
        return call("POST", "/api/auth/login", null, Map.of(
                "username", username,
                "password", password
        ), expectedStatus);
    }

}