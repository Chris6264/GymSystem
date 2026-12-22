package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthenticationCoverageIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void shouldAllowProfileRegistrationWithoutAuthentication() throws Exception {
        long usersBefore = count("users");

        registerTrainer("Carlos", "Ramirez", 1L);
        registerTrainee("Pedro", "Lopez");

        assertEquals(usersBefore + 2, count("users"));
    }

    @Test
    void shouldRejectAllProtectedEndpointsWithoutCredentials() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            callWithHeader(
                    endpoint.method(),
                    endpoint.path(),
                    null,
                    endpoint.payload(),
                    401
            );
        }
    }

    @Test
    void shouldRejectAllProtectedEndpointsWithIncorrectPassword() throws Exception {
        for (Endpoint endpoint : protectedEndpoints()) {
            Credentials credentials = endpoint.credentials();

            Credentials invalidCredentials = new Credentials(
                    credentials.username(),
                    credentials.password() + "x"
            );

            call(
                    endpoint.method(),
                    endpoint.path(),
                    invalidCredentials,
                    endpoint.payload(),
                    401
            );
        }
    }

    private List<Endpoint> protectedEndpoints() throws Exception {
        Credentials trainer = registerTrainer("Carlos", "Ramirez", 1L);
        Credentials trainee = registerTrainee("Pedro", "Lopez");

        String trainerPath = trainer(trainer);
        String traineePath = trainee(trainee);

        return List.of(

                // Authentication endpoints

                new Endpoint("GET", "/api/auth/login", trainer, null),

                new Endpoint("PUT", "/api/auth/password", trainer,
                        Map.of("newPassword", "NewPass123")),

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

                new Endpoint("GET", traineePath + "/unassigned-trainers", trainee, null),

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

                new Endpoint("GET", trainerPath + "/trainings", trainer, null)
        );
    }

    private record Endpoint(
            String method,
            String path,
            Credentials credentials,
            Object payload
    ) {}
}