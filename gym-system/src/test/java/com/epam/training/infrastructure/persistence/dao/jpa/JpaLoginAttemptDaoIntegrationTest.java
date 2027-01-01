package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.application.port.out.LoginAttemptDao;
import com.epam.training.domain.model.LoginAttempt;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class JpaLoginAttemptDaoIntegrationTest extends AbstractJpaIntegrationTest {

    @Autowired
    private LoginAttemptDao loginAttemptDao;

    @Autowired
    private GymFacade gymFacade;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaction() {
        return new TransactionTemplate(transactionManager);
    }

    @Test
    void shouldLockExistingUser() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();
        var username = trainer.profile().getUserName();

        transaction().executeWithoutResult(status ->
                assertEquals(userId, loginAttemptDao.lockUserByUsername(username).orElseThrow()));
    }

    @Test
    void shouldReturnEmptyForUnknownUser() {
        transaction().executeWithoutResult(status ->
                assertTrue(loginAttemptDao.lockUserByUsername("Unknown.User").isEmpty()));
    }

    @Test
    void shouldReturnEmptyWhenNoAttemptsExist() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();

        transaction().executeWithoutResult(status ->
                assertTrue(loginAttemptDao.findByUserId(userId).isEmpty()));
    }

    @Test
    void shouldPersistFailedAttempts() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();

        transaction().executeWithoutResult(status -> {
            loginAttemptDao.lockUserByUsername(trainer.profile().getUserName()).orElseThrow();
            loginAttemptDao.save(new LoginAttempt(userId, 1, null));
        });

        transaction().executeWithoutResult(status -> {
            var attempt = loginAttemptDao.findByUserId(userId).orElseThrow();

            assertEquals(userId, attempt.userId());
            assertEquals(1, attempt.failedAttempts());
            assertNull(attempt.lockedUntil());
        });
    }

    @Test
    void shouldUpdateExistingAttemptsAndLockExpiration() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();
        var lockedUntil = Instant.parse("2026-12-23T23:05:00Z");

        transaction().executeWithoutResult(status -> {
            loginAttemptDao.lockUserByUsername(trainer.profile().getUserName()).orElseThrow();
            loginAttemptDao.save(new LoginAttempt(userId, 1, null));
        });

        transaction().executeWithoutResult(status -> {
            loginAttemptDao.lockUserByUsername(trainer.profile().getUserName()).orElseThrow();
            loginAttemptDao.save(new LoginAttempt(userId, 3, lockedUntil));
        });

        transaction().executeWithoutResult(status -> {
            var attempt = loginAttemptDao.findByUserId(userId).orElseThrow();

            assertEquals(3, attempt.failedAttempts());
            assertEquals(lockedUntil, attempt.lockedUntil());
        });
    }

    @Test
    void shouldDeleteAttempts() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();

        transaction().executeWithoutResult(status -> {
            loginAttemptDao.lockUserByUsername(trainer.profile().getUserName()).orElseThrow();
            loginAttemptDao.save(new LoginAttempt(userId, 2, null));
        });

        transaction().executeWithoutResult(status -> {
            loginAttemptDao.lockUserByUsername(trainer.profile().getUserName()).orElseThrow();
            loginAttemptDao.deleteByUserId(userId);
        });

        transaction().executeWithoutResult(status ->
                assertTrue(loginAttemptDao.findByUserId(userId).isEmpty()));
    }

    @Test
    void shouldAllowDeletingNonexistentAttempts() {
        var trainer = gymFacade.createTrainer(TestDataFactory.createTrainer());
        var userId = trainer.profile().getUserId();

        transaction().executeWithoutResult(status ->
                assertDoesNotThrow(() -> loginAttemptDao.deleteByUserId(userId)));
    }
}