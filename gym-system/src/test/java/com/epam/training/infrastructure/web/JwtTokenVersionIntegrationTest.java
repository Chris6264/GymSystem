package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenVersionIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void registrationIssuesTokenWithInitialVersion() throws Exception {
        var response = call("POST", "/api/trainees", null, Map.of(
                "firstName", "John",
                "lastName", "Smith"
        ), 200);

        var user = registration(response);
        String token = body(response).path("accessToken").asText();

        var jwt = context.getBean(JwtDecoder.class).decode(token);
        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username()).orElseThrow();

        assertEquals(0L, stored.tokenVersion());
        assertEquals(0L, ((Number) jwt.getClaims().get("ver")).longValue());
    }

    @Test
    void passwordChangeInvalidatesAllPreviousAccessTokens() throws Exception {
        var user = registerTrainee("John", "Smith");

        String firstToken = login(user);
        String secondToken = login(user);
        String replacement = "NewSecretPass123!";

        assertNotEquals(firstToken, secondToken);

        noBody(callWithHeader(
                "PUT",
                "/api/auth/password",
                "Bearer " + firstToken,
                Map.of(
                        "currentPassword", user.password(),
                        "newPassword", replacement
                ),
                200
        ));

        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username()).orElseThrow();

        assertEquals(1L, stored.tokenVersion());

        problem(callWithHeader(
                "GET", trainee(user), "Bearer " + firstToken, null, 401
        ), 401);

        problem(callWithHeader(
                "GET", trainee(user), "Bearer " + secondToken, null, 401
        ), 401);

        String newToken = login(new Credentials(user.username(), replacement));

        var jwt = context.getBean(JwtDecoder.class).decode(newToken);

        assertEquals(1L, ((Number) jwt.getClaims().get("ver")).longValue());

        callWithHeader("GET", trainee(user), "Bearer " + newToken, null, 200);
    }
    @Test
    void reactivationDoesNotRestorePreviousAccessTokens() throws Exception {
        var user = registerTrainee("John", "Smith");
        String oldToken = login(user);

        noBody(callWithHeader(
                "PATCH",
                trainee(user) + "/status",
                "Bearer " + oldToken,
                Map.of("isActive", false),
                200
        ));

        var userDao = context.getBean(UserDao.class);
        var deactivated = userDao.selectByUsername(user.username()).orElseThrow();

        assertFalse(deactivated.active());
        assertEquals(1L, deactivated.tokenVersion());

        problem(callWithHeader(
                "GET", trainee(user), "Bearer " + oldToken, null, 401
        ), 401);

        problem(call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 401), 401);

        noBody(call("POST", "/api/auth/reactivate", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 200));

        var reactivated = userDao.selectByUsername(user.username()).orElseThrow();

        assertTrue(reactivated.active());
        assertEquals(2L, reactivated.tokenVersion());

        problem(callWithHeader(
                "GET", trainee(user), "Bearer " + oldToken, null, 401
        ), 401);

        String newToken = login(user);

        var jwt = context.getBean(JwtDecoder.class).decode(newToken);

        assertEquals(2L, ((Number) jwt.getClaims().get("ver")).longValue());

        callWithHeader("GET", trainee(user), "Bearer " + newToken, null, 200);
    }

    @Test
    void reactivationIsProtectedAgainstBruteForce() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = login(user);

        noBody(callWithHeader(
                "PATCH",
                trainee(user) + "/status",
                "Bearer " + token,
                Map.of("isActive", false),
                200
        ));

        for (int i = 0; i < 3; i++) {
            problem(call("POST", "/api/auth/reactivate", null, Map.of(
                    "username", user.username(),
                    "password", "WrongPassword123!"
            ), 401), 401);
        }

        problem(call("POST", "/api/auth/reactivate", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 401), 401);

        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username()).orElseThrow();

        assertFalse(stored.active());
        assertEquals(1L, stored.tokenVersion());
    }

    private String login(Credentials user) throws Exception {
        var response = call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 200);

        return body(response).path("accessToken").asText();
    }
}