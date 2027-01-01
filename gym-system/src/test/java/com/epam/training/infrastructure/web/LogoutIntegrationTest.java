package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.RevokedTokenDao;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogoutIntegrationTest extends AbstractRestIntegrationTest {

    private static final String LOGOUT_PATH = "/api/auth/logout";

    private String loginToken(Credentials user) throws Exception {
        var response = call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 200);

        return body(response).path("accessToken").asText();
    }

    @Test
    void shouldRevokeAccessTokenAfterLogout() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        var jwt = context.getBean(JwtDecoder.class).decode(token);
        var revokedTokenDao = context.getBean(RevokedTokenDao.class);

        assertFalse(revokedTokenDao.existsByTokenId(jwt.getId()));

        callWithHeader("GET", trainee(user), "Bearer " + token, null, 200);

        var response = callWithHeader("POST", LOGOUT_PATH, "Bearer " + token, null, 200);

        noBody(response);
        assertEquals("no-store", response.getResponse().getHeader("Cache-Control"));

        assertTrue(revokedTokenDao.existsByTokenId(jwt.getId()));
        assertEquals(1L, count("revoked_tokens"));

        problem(callWithHeader("GET", trainee(user), "Bearer " + token, null, 401), 401);
    }

    @Test
    void shouldNotRevokeOtherTokensBelongingToSameUser() throws Exception {
        var user = registerTrainee("John", "Smith");

        String firstToken = loginToken(user);
        String secondToken = loginToken(user);

        assertNotEquals(firstToken, secondToken);

        noBody(callWithHeader("POST", LOGOUT_PATH, "Bearer " + firstToken, null, 200));

        problem(callWithHeader("GET", trainee(user), "Bearer " + firstToken, null, 401), 401);

        callWithHeader("GET", trainee(user), "Bearer " + secondToken, null, 200);

        assertEquals(1L, count("revoked_tokens"));
    }

    @Test
    void shouldAllowNewLoginAfterLogout() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        String previousToken = loginToken(user);

        noBody(callWithHeader("POST", LOGOUT_PATH, "Bearer " + previousToken, null, 200));

        String newToken = loginToken(user);

        assertNotEquals(previousToken, newToken);

        callWithHeader("GET", trainer(user), "Bearer " + newToken, null, 200);

        problem(callWithHeader("GET", trainer(user), "Bearer " + previousToken, null, 401), 401);
    }

    @Test
    void shouldRejectRepeatedLogoutWithRevokedToken() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        noBody(callWithHeader("POST", LOGOUT_PATH, "Bearer " + token, null, 200));

        problem(callWithHeader("POST", LOGOUT_PATH, "Bearer " + token, null, 401), 401);

        assertEquals(1L, count("revoked_tokens"));
    }

    @Test
    void shouldRejectLogoutWithoutAuthentication() throws Exception {
        problem(call("POST", LOGOUT_PATH, null, null, 401), 401);

        assertEquals(0L, count("revoked_tokens"));
    }

    @Test
    void shouldRejectLogoutWithInvalidToken() throws Exception {
        problem(callWithHeader("POST", LOGOUT_PATH, "Bearer invalid-token", null, 401), 401);

        assertEquals(0L, count("revoked_tokens"));
    }

    @Test
    void shouldNotModifyUserCredentialsOrTokenVersion() throws Exception {
        var user = registerTrainee("John", "Smith");
        var userDao = context.getBean(UserDao.class);

        var before = userDao.selectByUsername(user.username()).orElseThrow();

        String token = loginToken(user);

        noBody(callWithHeader("POST", LOGOUT_PATH, "Bearer " + token, null, 200));

        var after = userDao.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.userId(), after.userId());
        assertEquals(before.password(), after.password());
        assertEquals(before.tokenVersion(), after.tokenVersion());
        assertEquals(before.active(), after.active());
    }

    @Test
    void shouldNotAffectOtherUsers() throws Exception {
        var trainee = registerTrainee("John", "Smith");
        var trainer = registerTrainer("Jane", "Smith", 1L);

        String traineeToken = loginToken(trainee);
        String trainerToken = loginToken(trainer);

        noBody(callWithHeader("POST", LOGOUT_PATH, "Bearer " + traineeToken, null, 200));

        problem(callWithHeader("GET", trainee(trainee), "Bearer " + traineeToken, null, 401), 401);

        callWithHeader("GET", trainer(trainer), "Bearer " + trainerToken, null, 200);

        assertEquals(1L, count("revoked_tokens"));
    }
}