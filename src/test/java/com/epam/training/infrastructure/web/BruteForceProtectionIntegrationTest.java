package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

class BruteForceProtectionIntegrationTest extends AbstractRestIntegrationTest {

    private long userId(Credentials credentials) {
        return context.getBean(UserDao.class)
                .selectByUsername(credentials.username())
                .orElseThrow()
                .userId();
    }

    private int failedAttempts(Credentials credentials) {
        return jdbcTemplate.queryForObject("""
                SELECT failed_attempts FROM public.login_attempts
                WHERE user_id = ?
                """, Integer.class, userId(credentials));
    }

    private void failedLogin(Credentials credentials) throws Exception {
        var invalid = new Credentials(credentials.username(), "IncorrectPassword");

        problem(call("GET", "/api/auth/login", invalid, null, 401), 401);
    }

    private void expireLock(Credentials credentials) {
        jdbcTemplate.update("""
                UPDATE public.login_attempts
                SET locked_until = CURRENT_TIMESTAMP - INTERVAL '1 second'
                WHERE user_id = ?
                """, userId(credentials));
    }

    @Test
    void shouldLockAccountAfterThreeFailedAttempts() throws Exception {
        var user = registerTrainee("John", "Smith");

        failedLogin(user);
        assertEquals(1, failedAttempts(user));

        failedLogin(user);
        assertEquals(2, failedAttempts(user));

        failedLogin(user);
        assertEquals(3, failedAttempts(user));

        problem(call("GET", "/api/auth/login", user, null, 401), 401);
    }

    @Test
    void shouldRejectAccessToProtectedResourcesWhenLocked() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (int i = 0; i < 3; i++) failedLogin(user);

        problem(call("GET", trainee(user), user, null, 401), 401);
        problem(call("GET", "/api/training-types", user, null, 401), 401);
    }

    @Test
    void shouldClearAttemptsAfterSuccessfulLogin() throws Exception {
        var user = registerTrainee("John", "Smith");

        failedLogin(user);
        failedLogin(user);

        assertEquals(2, failedAttempts(user));

        noBody(call("GET", "/api/auth/login", user, null, 200));

        assertEquals(0L, count("login_attempts"));

        failedLogin(user);

        assertEquals(1, failedAttempts(user));
    }

    @Test
    void shouldAllowAuthenticationAfterLockExpiration() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(user);

        problem(call("GET", "/api/auth/login", user, null, 401), 401);

        expireLock(user);

        noBody(call("GET", "/api/auth/login", user, null, 200));

        assertEquals(0L, count("login_attempts"));
    }

    @Test
    void shouldRestartCounterAfterLockExpiration() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (int i = 0; i < 3; i++) failedLogin(user);

        expireLock(user);

        failedLogin(user);

        assertEquals(1, failedAttempts(user));
    }

    @Test
    void shouldNotIncrementAttemptsWhileAccountIsLocked() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (int i = 0; i < 3; i++) failedLogin(user);

        failedLogin(user);
        failedLogin(user);

        assertEquals(3, failedAttempts(user));
    }

    @Test
    void shouldNotLockOtherAccounts() throws Exception {
        var trainee = registerTrainee("John", "Smith");
        var trainer = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(trainee);

        problem(call("GET", "/api/auth/login", trainee, null, 401), 401);

        noBody(call("GET", "/api/auth/login", trainer, null, 200));
    }

    @Test
    void shouldPreventBypassingLockThroughStatusEndpoint() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (int i = 0; i < 3; i++) failedLogin(user);

        problem(call("PATCH", trainee(user) + "/status", user, Map.of("isActive", false), 401), 401);

        assertTrue(context.getBean(UserDao.class).selectByUsername(user.username()).orElseThrow().active());
    }

    @Test
    void shouldShareFailedAttemptsBetweenSecurityFilterChains() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);
        var invalid = new Credentials(user.username(), "IncorrectPassword");

        failedLogin(user);
        failedLogin(user);

        problem(call("PATCH", trainer(user) + "/status", invalid, Map.of("isActive", false), 401), 401);

        assertEquals(3, failedAttempts(user));

        problem(call("GET", "/api/auth/login", user, null, 401), 401);
    }

    @Test
    void shouldNotCreateAttemptsForUnknownUsers() throws Exception {
        var unknown = new Credentials("Unknown.User", "IncorrectPassword");

        for (int i = 0; i < 3; i++) failedLogin(unknown);

        assertEquals(0L, count("login_attempts"));
    }

    @Test
    void shouldHandleConcurrentFailedLoginAttempts() throws Exception {
        var user = registerTrainee("John", "Smith");

        int concurrentAttempts = 6;

        var startSignal = new CountDownLatch(1);
        var futures = new ArrayList<Future<Void>>();

        try (var executor = Executors.newFixedThreadPool(concurrentAttempts)) {

            for (int i = 0; i < concurrentAttempts; i++) {
                futures.add(executor.submit(() -> {
                    startSignal.await();

                    failedLogin(user);

                    return null;
                }));
            }

            startSignal.countDown();

            for (var future : futures) future.get(30, TimeUnit.SECONDS);
        }

        assertEquals(3, failedAttempts(user));

        problem(call("GET", "/api/auth/login", user, null, 401), 401);
    }

    @Test
    void shouldNotExtendLockExpirationAfterAdditionalFailedAttempts() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(user);

        String query = """
            SELECT locked_until FROM public.login_attempts
            WHERE user_id = ?
            """;

        var before = jdbcTemplate.queryForObject(query, OffsetDateTime.class, userId(user));

        failedLogin(user);
        failedLogin(user);

        var after = jdbcTemplate.queryForObject(query, OffsetDateTime.class, userId(user));

        assertNotNull(before);
        assertEquals(before, after);
        assertEquals(3, failedAttempts(user));
    }

    @Test
    void shouldPreventLockedInactiveUserFromReactivatingAccount() throws Exception {
        var user = registerTrainee("John", "Smith");

        call("PATCH", trainee(user) + "/status", user, Map.of("isActive", false), 200);

        var invalid = new Credentials(user.username(), "IncorrectPassword");

        for (int i = 0; i < 3; i++) {
            problem(call("PATCH", trainee(user) + "/status", invalid, Map.of("isActive", true), 401), 401);
        }

        assertEquals(3, failedAttempts(user));

        problem(call("PATCH", trainee(user) + "/status", user, Map.of("isActive", true), 401), 401);

        assertFalse(context.getBean(UserDao.class).selectByUsername(user.username()).orElseThrow().active());
    }
}