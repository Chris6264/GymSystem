package com.epam.training.application.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthenticationGuardTest {

    private final AuthenticationGuard guard = new AuthenticationGuard();
    private final String username = "Test.User";

    private AuthenticatedUser user(UserRole role, boolean active) {
        return new AuthenticatedUser(1L, username, role, active);
    }

    @Test
    void acceptsTrainer() {
        var user = user(UserRole.TRAINER, true);
        assertSame(user, guard.requireTrainer(user));
        assertSame(user, guard.requireTrainer(user, username));
    }

    @Test
    void acceptsTrainee() {
        var user = user(UserRole.TRAINEE, true);
        assertSame(user, guard.requireTrainee(user));
        assertSame(user, guard.requireTrainee(user, username));
    }

    @Test
    void acceptsInactiveTraineeForReactivation() {
        var user = user(UserRole.TRAINEE, false);
        assertSame(user, guard.requireTraineeForReactivation(user, username));
    }

    @Test
    void acceptsInactiveTrainerForReactivation() {
        var user = user(UserRole.TRAINER, false);
        assertSame(user, guard.requireTrainerForReactivation(user, username));
    }

    @Test
    void acceptsActiveTrainerForReactivation() {
        var user = user(UserRole.TRAINER, true);
        assertSame(user, guard.requireTrainerForReactivation(user, username));
    }

    @Test
    void acceptsActiveTraineeForReactivation() {
        var user = user(UserRole.TRAINEE, true);
        assertSame(user, guard.requireTraineeForReactivation(user, username));
    }

    @Test
    void genericGuardAcceptsTrainer() {
        var user = user(UserRole.TRAINER, true);
        assertSame(user, guard.requireUser(user));
    }

    @Test
    void genericGuardAcceptsTrainee() {
        var user = user(UserRole.TRAINEE, true);
        assertSame(user, guard.requireUser(user));
    }

    @Test
    void genericGuardRejectsInactiveUser() {
        assertThrows(AuthenticationException.class, () -> guard.requireUser(user(UserRole.TRAINEE, false)));
    }

    @Test
    void inactiveTraineeCannotAccessRegularOperations() {
        var user = user(UserRole.TRAINEE, false);
        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(user, username));
    }

    @Test
    void inactiveTrainerCannotAccessRegularOperations() {
        var user = user(UserRole.TRAINER, false);
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(user, username));
    }

    @Test
    void rejectsTrainerAccessForTrainee() {
        var user = user(UserRole.TRAINEE, true);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainer(user));
    }

    @Test
    void rejectsTraineeAccessForTrainer() {
        var user = user(UserRole.TRAINER, true);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainee(user));
    }

    @Test
    void trainerCannotAccessAnotherProfile() {
        var user = user(UserRole.TRAINER, true);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainer(user, "Other.User"));
    }

    @Test
    void traineeCannotAccessAnotherProfile() {
        var user = user(UserRole.TRAINEE, true);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainee(user, "Other.User"));
    }

    @Test
    void trainerCannotReactivateAnotherProfile() {
        var user = user(UserRole.TRAINER, false);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainerForReactivation(user, "Other.User"));
    }

    @Test
    void traineeCannotReactivateAnotherProfile() {
        var user = user(UserRole.TRAINEE, false);
        assertThrows(AuthorizationException.class, () -> guard.requireTraineeForReactivation(user, "Other.User"));
    }

    @Test
    void traineeCannotReactivateAsTrainer() {
        var user = user(UserRole.TRAINEE, false);
        assertThrows(AuthorizationException.class, () -> guard.requireTrainerForReactivation(user, username));
    }

    @Test
    void trainerCannotReactivateAsTrainee() {
        var user = user(UserRole.TRAINER, false);
        assertThrows(AuthorizationException.class, () -> guard.requireTraineeForReactivation(user, username));
    }

    @Test
    void inactiveUserRejectedBeforeOwnershipCheck() {
        var user = user(UserRole.TRAINER, false);
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(user, "Other.User"));
    }

    @Test
    void nullUserRejected() {
        assertThrows(AuthenticationException.class, () -> guard.requireUser(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(null));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainer(null, username));
        assertThrows(AuthenticationException.class, () -> guard.requireTrainee(null, username));
    }

    @Test
    void reactivationRejectsNullUser() {
        assertThrows(AuthenticationException.class, () -> guard.requireTrainerForReactivation(null, username));
        assertThrows(AuthenticationException.class, () -> guard.requireTraineeForReactivation(null, username));
    }
}
