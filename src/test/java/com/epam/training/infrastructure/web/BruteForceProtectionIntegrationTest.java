package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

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

    private OffsetDateTime lockedUntil(Credentials credentials) {
        return jdbcTemplate.queryForObject("""
                SELECT locked_until FROM public.login_attempts
                WHERE user_id = ?
                """, OffsetDateTime.class, userId(credentials));
    }

    private MvcResult login(Credentials credentials, int expectedStatus) throws Exception {
        return call("POST", "/api/auth/login", null, Map.of(
                "username", credentials.username(),
                "password", credentials.password()
        ), expectedStatus);
    }

    private MvcResult reactivate(Credentials credentials, int expectedStatus) throws Exception {
        return call("POST", "/api/auth/reactivate", null, Map.of(
                "username", credentials.username(),
                "password", credentials.password()
        ), expectedStatus);
    }

    private void failedLogin(Credentials credentials) throws Exception {
        var invalid = new Credentials(credentials.username(), "IncorrectPassword");

        problem(login(invalid, 401), 401);
    }

    private void failedReactivation(Credentials credentials) throws Exception {
        var invalid = new Credentials(credentials.username(), "IncorrectPassword");

        problem(reactivate(invalid, 401), 401);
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

        var before = OffsetDateTime.now();

        failedLogin(user);
        assertEquals(3, failedAttempts(user));

        var after = OffsetDateTime.now();
        var expiration = lockedUntil(user);

        assertNotNull(expiration);

        assertFalse(expiration.isBefore(before.plusMinutes(5).minusSeconds(1)));
        assertFalse(expiration.isAfter(after.plusMinutes(5).plusSeconds(1)));

        problem(login(user, 401), 401);
    }

    @Test
    void shouldRejectAccessToProtectedResourcesWhenLocked() throws Exception {
        var user = registerTrainee("John", "Smith");

        call("GET", trainee(user), user, null, 200);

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

        var authenticated = loginCredentials(user);

        assertEquals(0L, count("login_attempts"));

        call("GET", trainee(authenticated), authenticated, null, 200);

        failedLogin(user);

        assertEquals(1, failedAttempts(user));
    }

    @Test
    void shouldAllowAuthenticationAfterLockExpiration() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(user);

        problem(login(user, 401), 401);

        expireLock(user);

        var authenticated = loginCredentials(user);

        assertEquals(0L, count("login_attempts"));

        call("GET", trainer(authenticated), authenticated, null, 200);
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

        problem(login(user, 401), 401);

        assertEquals(3, failedAttempts(user));
    }

    @Test
    void shouldNotLockOtherAccounts() throws Exception {
        var trainee = registerTrainee("John", "Smith");
        var trainer = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(trainee);

        problem(login(trainee, 401), 401);

        var authenticated = loginCredentials(trainer);

        call("GET", trainer(authenticated), authenticated, null, 200);

        assertEquals(3, failedAttempts(trainee));
    }

    @Test
    void shouldPreventBypassingLockThroughStatusEndpoint() throws Exception {
        var user = registerTrainee("John", "Smith");

        for (int i = 0; i < 3; i++) failedLogin(user);

        problem(call("PATCH", trainee(user) + "/status", user,
                Map.of("isActive", false), 401), 401);

        var stored = context.getBean(UserDao.class)
                .selectByUsername(user.username())
                .orElseThrow();

        assertTrue(stored.active());
    }

    @Test
    void shouldShareFailedAttemptsBetweenLoginAndReactivation() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        failedLogin(user);
        failedLogin(user);

        assertEquals(2, failedAttempts(user));

        failedReactivation(user);

        assertEquals(3, failedAttempts(user));

        problem(login(user, 401), 401);
        problem(reactivate(user, 401), 401);

        assertEquals(3, failedAttempts(user));
    }

    @Test
    void shouldNotCreateAttemptsForUnknownUsers() throws Exception {
        var unknown = new Credentials("Unknown.User", "IncorrectPassword");

        for (int i = 0; i < 3; i++) failedLogin(unknown);
        for (int i = 0; i < 3; i++) failedReactivation(unknown);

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

        problem(login(user, 401), 401);
    }

    @Test
    void shouldNotExtendLockExpirationAfterAdditionalFailedAttempts() throws Exception {
        var user = registerTrainer("Jane", "Smith", 1L);

        for (int i = 0; i < 3; i++) failedLogin(user);

        var before = lockedUntil(user);

        failedLogin(user);
        failedLogin(user);
        failedReactivation(user);

        var after = lockedUntil(user);

        assertNotNull(before);
        assertEquals(before, after);
        assertEquals(3, failedAttempts(user));
    }

    @Test
    void shouldPreventLockedInactiveUserFromReactivatingAccount() throws Exception {
        var user = registerTrainee("John", "Smith");
        var users = context.getBean(UserDao.class);

        noBody(call("PATCH", trainee(user) + "/status", user,
                Map.of("isActive", false), 200));

        var deactivated = users.selectByUsername(user.username()).orElseThrow();

        assertFalse(deactivated.active());

        for (int i = 0; i < 3; i++) failedReactivation(user);

        assertEquals(3, failedAttempts(user));

        problem(reactivate(user, 401), 401);

        var locked = users.selectByUsername(user.username()).orElseThrow();

        assertFalse(locked.active());
        assertEquals(deactivated.tokenVersion(), locked.tokenVersion());

        expireLock(user);

        noBody(reactivate(user, 200));

        var reactivated = users.selectByUsername(user.username()).orElseThrow();

        assertTrue(reactivated.active());
        assertEquals(deactivated.tokenVersion() + 1, reactivated.tokenVersion());
        assertEquals(0L, count("login_attempts"));

        problem(call("GET", trainee(user), user, null, 401), 401);

        var authenticated = loginCredentials(user);

        call("GET", trainee(authenticated), authenticated, null, 200);
    }
}