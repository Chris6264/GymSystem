package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationCoverageIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void shouldAllowProfileRegistrationWithoutAuthentication() throws Exception {
        long usersBefore = count("users");

        registerTrainer("Carlos", "Ramirez", 1L);
        registerTrainee("Pedro", "Lopez");

        assertEquals(usersBefore + 2, count("users"));
    }

    @Test
    void shouldRejectAllProtectedEndpointsWithoutBearerToken() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            problem(callWithHeader(
                    endpoint.method(),
                    endpoint.path(),
                    null,
                    endpoint.payload(),
                    401
            ), 401);
        }
    }

    @Test
    void shouldRejectAllProtectedEndpointsWithInvalidBearerToken() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            String invalidToken = tamperSignature(endpoint.credentials().accessToken());

            var result = callWithHeader(
                    endpoint.method(),
                    endpoint.path(),
                    "Bearer " + invalidToken,
                    endpoint.payload(),
                    401
            );

            problem(result, 401);

            var challenge = result.getResponse().getHeader("WWW-Authenticate");

            assertNotNull(challenge);
            assertTrue(challenge.startsWith("Bearer"));
            assertTrue(challenge.contains("invalid_token"));
        }
    }

    @Test
    void shouldRejectAllProtectedEndpointsWithBasicAuthentication() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            Credentials credentials = endpoint.credentials();

            String basic = "Basic " + Base64.getEncoder().encodeToString(
                    (credentials.username() + ":" + credentials.password())
                            .getBytes(StandardCharsets.UTF_8));

            var result = callWithHeader(
                    endpoint.method(),
                    endpoint.path(),
                    basic,
                    endpoint.payload(),
                    401
            );

            problem(result, 401);

            var challenge = result.getResponse().getHeader("WWW-Authenticate");

            assertNotNull(challenge);
            assertTrue(challenge.startsWith("Bearer"));
        }
    }

    private List<Endpoint> protectedEndpoints() throws Exception {
        Credentials trainer = registerTrainer("Carlos", "Ramirez", 1L);
        Credentials trainee = registerTrainee("Pedro", "Lopez");

        String trainerPath = trainer(trainer);
        String traineePath = trainee(trainee);

        return List.of(

                // Authentication endpoints

                new Endpoint("PUT", "/api/auth/password", trainer,
                        Map.of(
                                "currentPassword", trainer.password(),
                                "newPassword", "NewPass123!"
                        )),

                // Training catalog

                new Endpoint("GET", "/api/training-types", trainer, null),

                // Training creation

                new Endpoint("POST", "/api/trainings", trainer,
                        training(trainee, trainer, "Cardio", "2026-12-01", 60)),

                // Trainee endpoints

                new Endpoint("GET", traineePath, trainee, null),

                new Endpoint("PUT", traineePath, trainee,
                        Map.of(
                                "firstName", "Pedro",
                                "lastName", "Lopez",
                                "dateOfBirth", "2000-05-15",
                                "address", "Test address",
                                "isActive", true
                        )),

                new Endpoint("DELETE", traineePath, trainee, null),

                new Endpoint("PATCH", traineePath + "/status", trainee,
                        Map.of("isActive", false)),

                new Endpoint("GET", traineePath + "/unassigned-trainers",
                        trainee, null),

                new Endpoint("PUT", traineePath + "/trainers", trainee,
                        Map.of("trainers", List.of())),

                new Endpoint("GET", traineePath + "/trainings", trainee, null),

                // Trainer endpoints

                new Endpoint("GET", trainerPath, trainer, null),

                new Endpoint("PUT", trainerPath, trainer,
                        Map.of(
                                "firstName", "Carlos",
                                "lastName", "Ramirez",
                                "isActive", true
                        )),

                new Endpoint("PATCH", trainerPath + "/status", trainer,
                        Map.of("isActive", false)),

                new Endpoint("GET", trainerPath + "/trainings", trainer, null),

                new Endpoint("POST", "/api/auth/logout", trainer, null)
        );
    }

    private String tamperSignature(String token) {
        int signatureStart = token.lastIndexOf('.') + 1;

        char original = token.charAt(signatureStart);
        char replacement = original == 'A' ? 'B' : 'A';

        return token.substring(0, signatureStart)
                + replacement
                + token.substring(signatureStart + 1);
    }

    private record Endpoint(
            String method,
            String path,
            Credentials credentials,
            Object payload
    ) {}
}