package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JwtPasswordChangeIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void authenticatedUserCanChangePasswordUsingJwt() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);
        String replacement = "NewSecretPass123!";

        var response = callWithHeader(
                "PUT",
                "/api/auth/password",
                "Bearer " + token,
                Map.of(
                        "currentPassword", user.password(),
                        "newPassword", replacement
                ),
                200
        );

        noBody(response);

        assertEquals("no-store", response.getResponse().getHeader("Cache-Control"));

        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username()).orElseThrow();

        assertNotEquals(replacement, stored.password());
        assertTrue(stored.password().startsWith("$2"));

        problem(call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 401), 401);

        call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", replacement
        ), 200);
    }

    @Test
    void wrongCurrentPasswordDoesNotModifyStoredPassword() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);
        String token = login(user);

        var dao = context.getBean(UserDao.class);
        var before = dao.selectByUsername(user.username()).orElseThrow();

        problem(callWithHeader(
                "PUT",
                "/api/auth/password",
                "Bearer " + token,
                Map.of(
                        "currentPassword", "IncorrectPassword",
                        "newPassword", "NewSecretPass123!"
                ),
                401
        ), 401);

        var after = dao.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.password(), after.password());
    }

    @Test
    void threeIncorrectCurrentPasswordsLockUser() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        for (int i = 0; i < 3; i++) {
            problem(callWithHeader(
                    "PUT",
                    "/api/auth/password",
                    "Bearer " + token,
                    Map.of(
                            "currentPassword", "IncorrectPassword",
                            "newPassword", "NewSecretPass123!"
                    ),
                    401
            ), 401);
        }

        problem(call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 401), 401);

        problem(callWithHeader(
                "GET",
                "/api/training-types",
                "Bearer " + token,
                null,
                401
        ), 401);
    }

    @Test
    void missingCurrentPasswordReturns400() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        problem(callWithHeader(
                "PUT",
                "/api/auth/password",
                "Bearer " + token,
                Map.of("newPassword", "NewSecretPass123!"),
                400
        ), 400);
    }

    @Test
    void missingAccessTokenReturns401() throws Exception {
        problem(call("PUT", "/api/auth/password", null, Map.of(
                "currentPassword", "CurrentPass123!",
                "newPassword", "NewSecretPass123!"
        ), 401), 401);
    }

    private String login(Credentials credentials) throws Exception {
        var response = call("POST", "/api/auth/login", null, Map.of(
                "username", credentials.username(),
                "password", credentials.password()
        ), 200);

        return body(response).path("accessToken").asText();
    }
}