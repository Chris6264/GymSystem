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
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class GymFacadeIntegrationTest extends AbstractJpaIntegrationTest {

    private GymFacade facade() { return context.getBean(GymFacade.class); }

    private AuthenticatedUser authenticateForReactivation(String username, String password) {
        return context.getBean(AuthenticationUseCase.class).authenticateForReactivation(username, password);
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

        assertNotEquals(trainerPassword, users.selectByUsername(trainerUsername).orElseThrow().password());
        assertNotEquals(traineePassword, users.selectByUsername(traineeUsername).orElseThrow().password());

        assertTrue(gym.authenticateTrainer(trainerUsername, trainerPassword));
        assertTrue(gym.authenticateTrainee(traineeUsername, traineePassword));

        assertFalse(gym.authenticateTrainee(trainerUsername, trainerPassword));
        assertFalse(gym.authenticateTrainer(traineeUsername, traineePassword));

        var trainerUser = gym.authenticate(trainerUsername, trainerPassword);
        var traineeUser = gym.authenticate(traineeUsername, traineePassword);

        assertEquals(trainerUsername, gym.selectTrainer(trainerUser, trainerUsername).orElseThrow().username());
        assertEquals(traineeUsername, gym.selectTrainee(traineeUser, traineeUsername).orElseThrow().username());

        String newTrainerPassword = "NewTrainerPass12";
        String newTraineePassword = "NewTraineePass12";

        gym.changeTrainerPassword(trainerUsername, trainerPassword, newTrainerPassword);
        gym.changeTraineePassword(traineeUsername, traineePassword, newTraineePassword);

        assertFalse(gym.authenticateTrainer(trainerUsername, trainerPassword));
        assertFalse(gym.authenticateTrainee(traineeUsername, traineePassword));

        assertTrue(gym.authenticateTrainer(trainerUsername, newTrainerPassword));
        assertTrue(gym.authenticateTrainee(traineeUsername, newTraineePassword));

        var authenticatedTrainer = gym.authenticate(trainerUsername, newTrainerPassword);
        var authenticatedTrainee = gym.authenticate(traineeUsername, newTraineePassword);

        gym.deactivateTrainer(authenticatedTrainer, trainerUsername);
        gym.deactivateTrainee(authenticatedTrainee, traineeUsername);

        assertFalse(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertFalse(users.selectByUsername(traineeUsername).orElseThrow().active());

        assertFalse(gym.authenticateTrainer(trainerUsername, newTrainerPassword));
        assertFalse(gym.authenticateTrainee(traineeUsername, newTraineePassword));

        assertThrows(AuthenticationException.class, () -> gym.authenticate(trainerUsername, newTrainerPassword));
        assertThrows(AuthenticationException.class, () -> gym.authenticate(traineeUsername, newTraineePassword));

        var inactiveTrainer = authenticateForReactivation(trainerUsername, newTrainerPassword);
        var inactiveTrainee = authenticateForReactivation(traineeUsername, newTraineePassword);

        assertFalse(inactiveTrainer.active());
        assertFalse(inactiveTrainee.active());

        assertThrows(AuthenticationException.class, () -> gym.selectTrainer(inactiveTrainer, trainerUsername));
        assertThrows(AuthenticationException.class, () -> gym.selectTrainee(inactiveTrainee, traineeUsername));

        assertThrows(AuthenticationException.class, () -> gym.deactivateTrainer(inactiveTrainer, trainerUsername));
        assertThrows(AuthenticationException.class, () -> gym.deactivateTrainee(inactiveTrainee, traineeUsername));

        assertThrows(AuthenticationException.class, () -> gym.changeTrainerPassword(trainerUsername, newTrainerPassword, "AnotherPass123"));
        assertThrows(AuthenticationException.class, () -> gym.changeTraineePassword(traineeUsername, newTraineePassword, "AnotherPass123"));

        gym.activateTrainer(inactiveTrainer, trainerUsername);
        gym.activateTrainee(inactiveTrainee, traineeUsername);

        assertTrue(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertTrue(users.selectByUsername(traineeUsername).orElseThrow().active());

        assertTrue(gym.authenticateTrainer(trainerUsername, newTrainerPassword));
        assertTrue(gym.authenticateTrainee(traineeUsername, newTraineePassword));

        var activeTrainer = gym.authenticate(trainerUsername, newTrainerPassword);
        var activeTrainee = gym.authenticate(traineeUsername, newTraineePassword);

        assertTrue(gym.selectTrainer(activeTrainer, trainerUsername).orElseThrow().active());
        assertTrue(gym.selectTrainee(activeTrainee, traineeUsername).orElseThrow().active());

        assertThrows(ConflictException.class, () -> gym.activateTrainer(activeTrainer, trainerUsername));
        assertThrows(ConflictException.class, () -> gym.activateTrainee(activeTrainee, traineeUsername));

        var updatedTrainer = gym.updateTrainer(activeTrainer, trainerUsername, new TrainerProfileUpdate("New", "Trainer", true));
        var updatedTrainee = gym.updateTrainee(activeTrainee, traineeUsername, new TraineeProfileUpdate("New", "Trainee", LocalDate.of(2000, 1, 1), "New address", true));

        assertEquals(trainerUsername, updatedTrainer.username());
        assertEquals(traineeUsername, updatedTrainee.username());

        assertEquals(1L, updatedTrainer.specialization().getTrainingTypeId());
        assertEquals("New address", updatedTrainee.address());

        assertTrue(gym.authenticateTrainer(updatedTrainer.username(), newTrainerPassword));
        assertTrue(gym.authenticateTrainee(updatedTrainee.username(), newTraineePassword));

        gym.deleteTrainee(activeTrainee, traineeUsername);

        assertFalse(gym.authenticateTrainee(traineeUsername, newTraineePassword));
    }

    @Test
    void trainingAndAssignmentLifecycleEnforcesOwnership() {
        var gym = facade();

        var trainer = gym.createTrainer(TestDataFactory.createTrainer());
        var trainee = gym.createTrainee(TestDataFactory.createTrainee());
        var other = gym.createTrainee(TestDataFactory.createTrainee());

        var trainerUser = gym.authenticate(trainer.profile().getUserName(), trainer.initialPassword());
        var traineeUser = gym.authenticate(trainee.profile().getUserName(), trainee.initialPassword());
        var unrelated = gym.authenticate(other.profile().getUserName(), other.initialPassword());

        assertEquals(1, gym.getUnassignedTrainers(traineeUser, traineeUser.username()).size());

        assertEquals(1, gym.updateTraineeTrainers(traineeUser, traineeUser.username(), new TrainerAssignmentRequest(Set.of(trainerUser.username()))).size());

        assertTrue(gym.getUnassignedTrainers(traineeUser, traineeUser.username()).isEmpty());

        var day = LocalDate.of(2026, 12, 1);

        var creation = new TrainingCreationRequest(traineeUser.username(), trainerUser.username(), "Cardio", day, Duration.ofHours(1));

        var training = gym.createTraining(trainerUser, creation);

        assertNotNull(training.getTrainingId());

        assertEquals(1, gym.getTrainerTrainings(trainerUser, trainerUser.username(), new TrainerTrainingCriteria(day, day, null)).size());
        assertEquals(1, gym.getTraineeTrainings(traineeUser, traineeUser.username(), new TraineeTrainingCriteria(day, day, null, 1L)).size());

        assertTrue(gym.selectTraining(trainerUser, training.getTrainingId()).isPresent());
        assertTrue(gym.selectTraining(traineeUser, training.getTrainingId()).isPresent());
        assertTrue(gym.selectTraining(unrelated, training.getTrainingId()).isEmpty());

        assertTrue(gym.getTraineeTrainings(unrelated, unrelated.username(), new TraineeTrainingCriteria(null, null, null, null)).isEmpty());

        assertThrows(AuthorizationException.class, () -> gym.createTraining(traineeUser, creation));
        assertThrows(AuthorizationException.class, () -> gym.getUnassignedTrainers(trainerUser, trainerUser.username()));

        gym.updateTraineeTrainers(traineeUser, traineeUser.username(), new TrainerAssignmentRequest(Set.of()));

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

        var trainerUser = gym.authenticate(trainerUsername, trainerPassword);
        var traineeUser = gym.authenticate(traineeUsername, traineePassword);

        var outsiderTrainer = gym.authenticate(otherTrainer.profile().getUserName(), otherTrainer.initialPassword());
        var outsiderTrainee = gym.authenticate(otherTrainee.profile().getUserName(), otherTrainee.initialPassword());

        gym.deactivateTrainer(trainerUser, trainerUsername);
        gym.deactivateTrainee(traineeUser, traineeUsername);

        assertThrows(AuthenticationException.class, () -> authenticateForReactivation(trainerUsername, "InvalidPassword"));
        assertThrows(AuthenticationException.class, () -> authenticateForReactivation(traineeUsername, "InvalidPassword"));

        var inactiveTrainer = authenticateForReactivation(trainerUsername, trainerPassword);
        var inactiveTrainee = authenticateForReactivation(traineeUsername, traineePassword);

        assertFalse(inactiveTrainer.active());
        assertFalse(inactiveTrainee.active());

        assertThrows(AuthorizationException.class, () -> gym.activateTrainer(outsiderTrainer, trainerUsername));
        assertThrows(AuthorizationException.class, () -> gym.activateTrainee(outsiderTrainee, traineeUsername));

        assertThrows(AuthorizationException.class, () -> gym.activateTrainer(inactiveTrainee, trainerUsername));
        assertThrows(AuthorizationException.class, () -> gym.activateTrainee(inactiveTrainer, traineeUsername));

        var users = context.getBean(UserDao.class);

        assertFalse(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertFalse(users.selectByUsername(traineeUsername).orElseThrow().active());

        gym.activateTrainer(inactiveTrainer, trainerUsername);
        gym.activateTrainee(inactiveTrainee, traineeUsername);

        assertTrue(gym.authenticateTrainer(trainerUsername, trainerPassword));
        assertTrue(gym.authenticateTrainee(traineeUsername, traineePassword));

        assertTrue(users.selectByUsername(trainerUsername).orElseThrow().active());
        assertTrue(users.selectByUsername(traineeUsername).orElseThrow().active());
    }
}