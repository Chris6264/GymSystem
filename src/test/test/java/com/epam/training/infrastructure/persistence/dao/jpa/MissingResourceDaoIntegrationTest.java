package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MissingResourceDaoIntegrationTest extends AbstractJpaIntegrationTest {
    @Test void cannotUpdatePasswordOfMissingUser() {
        var dao = context.getBean(UserDao.class);
        assertMissingResource(assertThrows(RuntimeException.class, () -> dao.updatePassword(Long.MAX_VALUE, "hash")));
    }
    @Test void cannotAssignTrainersToMissingTrainee() {
        assertMissingResource(assertThrows(RuntimeException.class, () -> traineeDao.updateTrainers("Missing.User", Set.of())));
    }
    private void assertMissingResource(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ResourceNotFoundException) return;
        }
        fail("Expected ResourceNotFoundException", failure);
    }
}
