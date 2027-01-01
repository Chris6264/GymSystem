package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class JpaUserDaoIntegrationTest extends AbstractJpaIntegrationTest {

    private UserDao users() {
        return context.getBean(UserDao.class);
    }

    @Test
    void globalUsernameLookup() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());
        var trainee = traineeDao.create(TestDataFactory.createTrainee());

        assertTrue(users().existsByUsername(trainer.getUserName()));
        assertTrue(users().existsByUsername(trainee.getUserName()));
        assertFalse(users().existsByUsername("missing"));

        var found = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertEquals(trainer.getUserId(), found.userId());
        assertEquals(trainer.getPassword(), found.password());
        assertEquals(0L, found.tokenVersion());

        assertTrue(users().selectByUsername("missing").isEmpty());
    }

    @Test
    void updatePasswordAndStatusPersistWithoutOverwritingOtherFields() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var before = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertTrue(users().updatePasswordIfCurrent(
                before.userId(),
                before.tokenVersion(),
                before.password(),
                "new-hash"
        ));

        var passwordChanged = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertEquals("new-hash", passwordChanged.password());
        assertEquals(before.tokenVersion() + 1, passwordChanged.tokenVersion());
        assertTrue(passwordChanged.active());

        assertTrue(users().updateActiveStatus(trainer.getUserId(), false));
        assertFalse(users().updateActiveStatus(trainer.getUserId(), false));

        var deactivated = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertEquals("new-hash", deactivated.password());
        assertFalse(deactivated.active());
        assertEquals(before.tokenVersion() + 2, deactivated.tokenVersion());

        assertTrue(users().updateActiveStatus(trainer.getUserId(), true));
        assertFalse(users().updateActiveStatus(trainer.getUserId(), true));
        assertFalse(users().updateActiveStatus(Long.MAX_VALUE, true));

        var reactivated = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertTrue(reactivated.active());
        assertEquals("new-hash", reactivated.password());
        assertEquals(before.tokenVersion() + 3, reactivated.tokenVersion());

        var persisted = trainerDao.select(trainer.getTrainerId()).orElseThrow();

        assertEquals(trainer.getFirstName(), persisted.getFirstName());
        assertEquals(trainer.getLastName(), persisted.getLastName());
        assertEquals(trainer.getUserName(), persisted.getUserName());
    }

    @Test
    void passwordUpdateRejectsIncorrectCurrentPassword() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var before = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertFalse(users().updatePasswordIfCurrent(
                before.userId(),
                before.tokenVersion(),
                "incorrect-hash",
                "new-hash"
        ));

        var after = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertEquals(before.password(), after.password());
        assertEquals(before.tokenVersion(), after.tokenVersion());
    }

    @Test
    void passwordUpdateRejectsStaleTokenVersion() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var before = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertTrue(users().updatePasswordIfCurrent(
                before.userId(),
                before.tokenVersion(),
                before.password(),
                "first-new-hash"
        ));

        assertFalse(users().updatePasswordIfCurrent(
                before.userId(),
                before.tokenVersion(),
                "first-new-hash",
                "second-new-hash"
        ));

        var stored = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertEquals("first-new-hash", stored.password());
        assertEquals(before.tokenVersion() + 1, stored.tokenVersion());
    }

    @Test
    void passwordUpdateRejectsInactiveUser() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        assertTrue(users().updateActiveStatus(trainer.getUserId(), false));

        var before = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertFalse(users().updatePasswordIfCurrent(
                before.userId(),
                before.tokenVersion(),
                before.password(),
                "new-hash"
        ));

        var after = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertFalse(after.active());
        assertEquals(before.password(), after.password());
        assertEquals(before.tokenVersion(), after.tokenVersion());
    }

    @Test
    void passwordUpdateRejectsMissingUser() {
        assertFalse(users().updatePasswordIfCurrent(
                Long.MAX_VALUE, 0L, "old-hash", "new-hash"));
    }

    @Test
    void concurrentPasswordUpdatesAllowOnlyOneSuccessfulChange() throws Exception {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var before = users().selectByUsername(trainer.getUserName()).orElseThrow();

        var startSignal = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {

            var first = executor.submit(() -> {
                startSignal.await();

                return users().updatePasswordIfCurrent(
                        before.userId(),
                        before.tokenVersion(),
                        before.password(),
                        "first-hash"
                );
            });

            var second = executor.submit(() -> {
                startSignal.await();

                return users().updatePasswordIfCurrent(
                        before.userId(),
                        before.tokenVersion(),
                        before.password(),
                        "second-hash"
                );
            });

            startSignal.countDown();

            boolean firstUpdated = first.get(30, TimeUnit.SECONDS);
            boolean secondUpdated = second.get(30, TimeUnit.SECONDS);

            assertTrue(firstUpdated ^ secondUpdated,
                    "Exactly one concurrent password update must succeed");

            var stored = users().selectByUsername(trainer.getUserName()).orElseThrow();

            assertEquals(firstUpdated ? "first-hash" : "second-hash", stored.password());
            assertEquals(before.tokenVersion() + 1, stored.tokenVersion());
        }
    }

    @Test
    void reactivationRequiresInactiveUserAndCurrentTokenVersion() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());

        var initial = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertFalse(users().reactivateIfCurrent(
                initial.userId(), initial.tokenVersion()));

        assertTrue(users().updateActiveStatus(initial.userId(), false));

        var inactive = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertFalse(inactive.active());
        assertEquals(initial.tokenVersion() + 1, inactive.tokenVersion());

        assertFalse(users().reactivateIfCurrent(
                initial.userId(), initial.tokenVersion()));

        assertTrue(users().reactivateIfCurrent(
                inactive.userId(), inactive.tokenVersion()));

        var reactivated = users().selectByUsername(trainer.getUserName()).orElseThrow();

        assertTrue(reactivated.active());
        assertEquals(initial.password(), reactivated.password());
        assertEquals(initial.tokenVersion() + 2, reactivated.tokenVersion());

        assertFalse(users().reactivateIfCurrent(
                reactivated.userId(), reactivated.tokenVersion()));

        assertEquals(reactivated.tokenVersion(),
                users().selectByUsername(trainer.getUserName()).orElseThrow().tokenVersion());
    }

    @Test
    void reactivationRejectsMissingUser() {
        assertFalse(users().reactivateIfCurrent(Long.MAX_VALUE, 0L));
    }

    @Test
    void databaseEnforcesUsernameUniquenessAcrossProfileTypes() {
        var trainer = trainerDao.create(TestDataFactory.createTrainer());
        var trainee = TestDataFactory.createTrainee();

        trainee.setUserName(trainer.getUserName());

        assertThrows(DataIntegrityViolationException.class,
                () -> traineeDao.create(trainee));

        assertEquals(1L, jdbcTemplate.queryForObject("SELECT count(*) FROM users", Long.class));
    }
}