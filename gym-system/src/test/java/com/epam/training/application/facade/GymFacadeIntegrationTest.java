package com.epam.training.application.facade;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.UserAuthenticator;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.UserRole;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GymFacadeIntegrationTest extends AbstractJpaIntegrationTest {

    private GymFacade facade() {
        return context.getBean(GymFacade.class);
    }

    private AuthenticatedUser authenticate(String username, String password) {
        return context.getBean(UserAuthenticator.class).authenticate(username, password);
    }

    private AuthenticatedUser inactiveUser(AuthenticatedUser previous) {
        var stored = context.getBean(UserDao.class)
                .selectByUsername(previous.username())
                .orElseThrow();

        return new AuthenticatedUser(
                stored.userId(),
                stored.userName(),
                previous.role(),
                stored.active(),
                stored.tokenVersion()
        );
    }

    @Test
    void profileLifecycleAndPasswordChanges() {
        var gym = facade();

        var trainer = gym.createTrainer(TestDataFactory.createTrainer());
        var trainee = gym.createTrainee(TestDataFactory.createTrainee());

        String trainerUsername = trainer.profile().getUserName();
        String traineeUsername = trainee.profile().getUserName();

        String trainerPassword = trainer.initialPassword();
        String traineePassword = trainee.initialPassword();

        var users = context.getBean(UserDao.class);

        assertNull(trainer.profile().getPassword());
        assertNull(trainee.profile().getPassword());

        assertNotEquals(trainerPassword,
                users.selectByUsername(trainerUsername).orElseThrow().password());

        assertNotEquals(traineePassword,
                users.selectByUsername(traineeUsername).orElseThrow().password());

        assertFalse(gym.login(trainerUsername, trainerPassword).token().isBlank());
        assertFalse(gym.login(traineeUsername, traineePassword).token().isBlank());

        var trainerUser = authenticate(trainerUsername, trainerPassword);
        var traineeUser = authenticate(traineeUsername, traineePassword);

        assertEquals(UserRole.TRAINER, trainerUser.role());
        assertEquals(UserRole.TRAINEE, traineeUser.role());

        assertThrows(AuthorizationException.class,
                () -> gym.selectTrainer(traineeUser, trainerUsername));

        assertThrows(AuthorizationException.class,
                () -> gym.selectTrainee(trainerUser, traineeUsername));

        assertEquals(trainerUsername,
                gym.selectTrainer(trainerUser, trainerUsername).orElseThrow().username());

        assertEquals(traineeUsername,
                gym.selectTrainee(traineeUser, traineeUsername).orElseThrow().username());

        String newTrainerPassword = "NewTrainerPass12";
        String newTraineePassword = "NewTraineePass12";

        gym.changePassword(trainerUser, trainerPassword, newTrainerPassword);
        gym.changePassword(traineeUser, traineePassword, newTraineePassword);

        assertThrows(AuthenticationException.class,
                () -> gym.login(trainerUsername, trainerPassword));

        assertThrows(AuthenticationException.class,
                () -> gym.login(traineeUsername, traineePassword));

        var authenticatedTrainer = authenticate(trainerUsername, newTrainerPassword);
        var authenticatedTrainee = authenticate(traineeUsername, newTraineePassword);

        assertEquals(trainerUser.tokenVersion() + 1, authenticatedTrainer.tokenVersion());
        assertEquals(traineeUser.tokenVersion() + 1, authenticatedTrainee.tokenVersion());

        gym.deactivateTrainer(authenticatedTrainer, trainerUsername);
        gym.deactivateTrainee(authenticatedTrainee, traineeUsername);

        assertFalse(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertFalse(users.selectByUsername(traineeUsername).orElseThrow().active());

        assertThrows(AuthenticationException.class,
                () -> gym.login(trainerUsername, newTrainerPassword));

        assertThrows(AuthenticationException.class,
                () -> gym.login(traineeUsername, newTraineePassword));

        var inactiveTrainer = inactiveUser(authenticatedTrainer);
        var inactiveTrainee = inactiveUser(authenticatedTrainee);

        assertFalse(inactiveTrainer.active());
        assertFalse(inactiveTrainee.active());

        assertThrows(AuthenticationException.class,
                () -> gym.selectTrainer(inactiveTrainer, trainerUsername));

        assertThrows(AuthenticationException.class,
                () -> gym.selectTrainee(inactiveTrainee, traineeUsername));

        assertThrows(AuthenticationException.class,
                () -> gym.deactivateTrainer(inactiveTrainer, trainerUsername));

        assertThrows(AuthenticationException.class,
                () -> gym.deactivateTrainee(inactiveTrainee, traineeUsername));

        assertThrows(AuthenticationException.class,
                () -> gym.changePassword(inactiveTrainer, newTrainerPassword, "AnotherPass123"));

        assertThrows(AuthenticationException.class,
                () -> gym.changePassword(inactiveTrainee, newTraineePassword, "AnotherPass123"));

        gym.reactivate(trainerUsername, newTrainerPassword);
        gym.reactivate(traineeUsername, newTraineePassword);

        assertTrue(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertTrue(users.selectByUsername(traineeUsername).orElseThrow().active());

        var activeTrainer = authenticate(trainerUsername, newTrainerPassword);
        var activeTrainee = authenticate(traineeUsername, newTraineePassword);

        assertEquals(inactiveTrainer.tokenVersion() + 1, activeTrainer.tokenVersion());
        assertEquals(inactiveTrainee.tokenVersion() + 1, activeTrainee.tokenVersion());

        assertTrue(gym.selectTrainer(activeTrainer, trainerUsername).orElseThrow().active());
        assertTrue(gym.selectTrainee(activeTrainee, traineeUsername).orElseThrow().active());

        assertThrows(ConflictException.class,
                () -> gym.reactivate(trainerUsername, newTrainerPassword));

        assertThrows(ConflictException.class,
                () -> gym.reactivate(traineeUsername, newTraineePassword));

        var updatedTrainer = gym.updateTrainer(activeTrainer, trainerUsername,
                new TrainerProfileUpdate("New", "Trainer", true));

        var updatedTrainee = gym.updateTrainee(activeTrainee, traineeUsername,
                new TraineeProfileUpdate(
                        "New", "Trainee", LocalDate.of(2000, 1, 1),
                        "New address", true));

        assertEquals(trainerUsername, updatedTrainer.username());
        assertEquals(traineeUsername, updatedTrainee.username());

        assertEquals(1L, updatedTrainer.specialization().getTrainingTypeId());
        assertEquals("New address", updatedTrainee.address());

        assertEquals(activeTrainer.tokenVersion(),
                authenticate(updatedTrainer.username(), newTrainerPassword).tokenVersion());

        assertEquals(activeTrainee.tokenVersion(),
                authenticate(updatedTrainee.username(), newTraineePassword).tokenVersion());

        gym.deleteTrainee(activeTrainee, traineeUsername);

        assertThrows(AuthenticationException.class,
                () -> gym.login(traineeUsername, newTraineePassword));
    }

    @Test
    void trainingAndAssignmentLifecycleEnforcesOwnership() {
        var gym = facade();

        var trainer = gym.createTrainer(TestDataFactory.createTrainer());
        var trainee = gym.createTrainee(TestDataFactory.createTrainee());
        var other = gym.createTrainee(TestDataFactory.createTrainee());

        var trainerUser = authenticate(
                trainer.profile().getUserName(), trainer.initialPassword());

        var traineeUser = authenticate(
                trainee.profile().getUserName(), trainee.initialPassword());

        var unrelated = authenticate(
                other.profile().getUserName(), other.initialPassword());

        assertEquals(1,
                gym.getUnassignedTrainers(traineeUser, traineeUser.username()).size());

        assertEquals(1, gym.updateTraineeTrainers(
                traineeUser,
                traineeUser.username(),
                new TrainerAssignmentRequest(Set.of(trainerUser.username()))
        ).size());

        assertTrue(gym.getUnassignedTrainers(
                traineeUser, traineeUser.username()).isEmpty());

        var day = LocalDate.of(2026, 12, 1);

        var creation = new TrainingCreationRequest(
                traineeUser.username(), trainerUser.username(),
                "Cardio", day, Duration.ofHours(1));

        var training = gym.createTraining(trainerUser, creation);

        assertNotNull(training.getTrainingId());

        assertEquals(1, gym.getTrainerTrainings(
                trainerUser,
                trainerUser.username(),
                new TrainerTrainingCriteria(day, day, null)
        ).size());

        assertEquals(1, gym.getTraineeTrainings(
                traineeUser,
                traineeUser.username(),
                new TraineeTrainingCriteria(day, day, null, 1L)
        ).size());

        assertTrue(gym.selectTraining(trainerUser, training.getTrainingId()).isPresent());
        assertTrue(gym.selectTraining(traineeUser, training.getTrainingId()).isPresent());
        assertTrue(gym.selectTraining(unrelated, training.getTrainingId()).isEmpty());

        assertTrue(gym.getTraineeTrainings(
                unrelated,
                unrelated.username(),
                new TraineeTrainingCriteria(null, null, null, null)
        ).isEmpty());

        assertThrows(AuthorizationException.class,
                () -> gym.createTraining(traineeUser, creation));

        assertThrows(AuthorizationException.class,
                () -> gym.getUnassignedTrainers(trainerUser, trainerUser.username()));

        gym.updateTraineeTrainers(
                traineeUser, traineeUser.username(),
                new TrainerAssignmentRequest(Set.of()));

        assertTrue(gym.selectTraining(traineeUser, training.getTrainingId()).isPresent());

        gym.deleteTrainee(traineeUser, traineeUser.username());

        assertTrue(trainingDao.select(training.getTrainingId()).isEmpty());
        assertTrue(trainerDao.select(trainer.profile().getTrainerId()).isPresent());
    }

    @Test
    void reactivationRequiresValidCredentialsAndOwnership() {
        var gym = facade();

        var trainer = gym.createTrainer(TestDataFactory.createTrainer());
        var trainee = gym.createTrainee(TestDataFactory.createTrainee());
        var otherTrainer = gym.createTrainer(TestDataFactory.createTrainer());
        var otherTrainee = gym.createTrainee(TestDataFactory.createTrainee());

        String trainerUsername = trainer.profile().getUserName();
        String traineeUsername = trainee.profile().getUserName();

        String trainerPassword = trainer.initialPassword();
        String traineePassword = trainee.initialPassword();

        var trainerUser = authenticate(trainerUsername, trainerPassword);
        var traineeUser = authenticate(traineeUsername, traineePassword);

        var outsiderTrainer = authenticate(
                otherTrainer.profile().getUserName(), otherTrainer.initialPassword());

        var outsiderTrainee = authenticate(
                otherTrainee.profile().getUserName(), otherTrainee.initialPassword());

        gym.deactivateTrainer(trainerUser, trainerUsername);
        gym.deactivateTrainee(traineeUser, traineeUsername);

        assertThrows(AuthenticationException.class,
                () -> gym.reactivate(trainerUsername, "InvalidPassword"));

        assertThrows(AuthenticationException.class,
                () -> gym.reactivate(traineeUsername, "InvalidPassword"));

        var inactiveTrainer = inactiveUser(trainerUser);
        var inactiveTrainee = inactiveUser(traineeUser);

        assertFalse(inactiveTrainer.active());
        assertFalse(inactiveTrainee.active());

        assertThrows(AuthorizationException.class,
                () -> gym.activateTrainer(outsiderTrainer, trainerUsername));

        assertThrows(AuthorizationException.class,
                () -> gym.activateTrainee(outsiderTrainee, traineeUsername));

        assertThrows(AuthorizationException.class,
                () -> gym.activateTrainer(inactiveTrainee, trainerUsername));

        assertThrows(AuthorizationException.class,
                () -> gym.activateTrainee(inactiveTrainer, traineeUsername));

        var users = context.getBean(UserDao.class);

        assertFalse(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertFalse(users.selectByUsername(traineeUsername).orElseThrow().active());

        gym.reactivate(trainerUsername, trainerPassword);
        gym.reactivate(traineeUsername, traineePassword);

        var activeTrainer = authenticate(trainerUsername, trainerPassword);
        var activeTrainee = authenticate(traineeUsername, traineePassword);

        assertTrue(activeTrainer.active());
        assertTrue(activeTrainee.active());

        assertEquals(UserRole.TRAINER, activeTrainer.role());
        assertEquals(UserRole.TRAINEE, activeTrainee.role());

        assertEquals(inactiveTrainer.tokenVersion() + 1, activeTrainer.tokenVersion());
        assertEquals(inactiveTrainee.tokenVersion() + 1, activeTrainee.tokenVersion());

        assertTrue(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertTrue(users.selectByUsername(traineeUsername).orElseThrow().active());
    }
}