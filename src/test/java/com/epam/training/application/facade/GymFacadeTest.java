package com.epam.training.application.facade;

import com.epam.training.application.dto.*;
import com.epam.training.application.port.in.*;
import com.epam.training.domain.model.UserRole;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    @Mock
    TraineeUseCase trainees;

    @Mock
    TrainerUseCase trainers;

    @Mock
    TrainingUseCase trainings;

    @Mock
    TrainingTypeUseCase types;

    @Mock
    RegistrationUseCase registration;

    @Mock
    LoginUseCase loginUseCase;

    @Mock
    PasswordChangeUseCase passwordChange;

    @Mock
    ReactivationUseCase reactivation;

    @Mock
    LogoutUseCase logout;

    @InjectMocks
    GymFacade facade;

    private static final String PASSWORD = "TestPass123";

    private final AuthenticatedUser trainee =
            new AuthenticatedUser(1L, "John.Smith", UserRole.TRAINEE, true);

    private final AuthenticatedUser trainer =
            new AuthenticatedUser(2L, "Jane.Smith", UserRole.TRAINER, true);

    private final TraineeProfile traineeProfile =
            new TraineeProfile(trainee.username(), "John", "Smith",
                    LocalDate.of(2000, 5, 15), "Test address", true, List.of());

    private final TrainerProfile trainerProfile =
            new TrainerProfile(trainer.username(), "Jane", "Smith",
                    TestData.type(), true, List.of());

    @Test
    void createTraineeDelegates() {
        var entity = TestData.trainee();
        var result = new ProfileCreationResult<>(entity, PASSWORD);

        when(trainees.create(entity)).thenReturn(result);

        assertSame(result, facade.createTrainee(entity));
    }

    @Test
    void createTrainerDelegates() {
        var entity = TestData.trainer();
        var result = new ProfileCreationResult<>(entity, PASSWORD);

        when(trainers.create(entity)).thenReturn(result);

        assertSame(result, facade.createTrainer(entity));
    }

    @Test
    void selectTraineeDelegates() {
        when(trainees.select(trainee, trainee.username()))
                .thenReturn(Optional.of(traineeProfile));

        assertSame(traineeProfile,
                facade.selectTrainee(trainee, trainee.username()).orElseThrow());
    }

    @Test
    void selectTrainerDelegates() {
        when(trainers.select(trainer, trainer.username()))
                .thenReturn(Optional.of(trainerProfile));

        assertSame(trainerProfile,
                facade.selectTrainer(trainer, trainer.username()).orElseThrow());
    }

    @Test
    void missingProfilesReturnEmpty() {
        when(trainees.select(trainee, trainee.username())).thenReturn(Optional.empty());
        when(trainers.select(trainer, trainer.username())).thenReturn(Optional.empty());

        assertTrue(facade.selectTrainee(trainee, trainee.username()).isEmpty());
        assertTrue(facade.selectTrainer(trainer, trainer.username()).isEmpty());
    }

    @Test
    void updateTraineeDelegates() {
        var update = new TraineeProfileUpdate("John", "New", null, null, true);

        when(trainees.update(trainee, trainee.username(), update))
                .thenReturn(traineeProfile);

        assertSame(traineeProfile,
                facade.updateTrainee(trainee, trainee.username(), update));
    }

    @Test
    void updateTrainerDelegates() {
        var update = new TrainerProfileUpdate("Jane", "New", true);

        when(trainers.update(trainer, trainer.username(), update))
                .thenReturn(trainerProfile);

        assertSame(trainerProfile,
                facade.updateTrainer(trainer, trainer.username(), update));
    }

    @Test
    void deleteTraineeDelegates() {
        facade.deleteTrainee(trainee, trainee.username());

        verify(trainees).delete(trainee, trainee.username());
    }

    @Test
    void traineeStatusDelegates() {
        facade.activateTrainee(trainee, trainee.username());
        facade.deactivateTrainee(trainee, trainee.username());

        verify(trainees).activate(trainee, trainee.username());
        verify(trainees).deactivate(trainee, trainee.username());
    }

    @Test
    void trainerStatusDelegates() {
        facade.activateTrainer(trainer, trainer.username());
        facade.deactivateTrainer(trainer, trainer.username());

        verify(trainers).activate(trainer, trainer.username());
        verify(trainers).deactivate(trainer, trainer.username());
    }

    @Test
    void trainingCreationDelegates() {
        var creation = new TrainingCreationRequest(
                trainee.username(), trainer.username(), "Cardio",
                LocalDate.of(2026, 12, 1), Duration.ofMinutes(60));

        var expected = TestData.training();

        when(trainings.create(trainer, creation)).thenReturn(expected);

        assertSame(expected, facade.createTraining(trainer, creation));
    }

    @Test
    void trainingSelectionDelegates() {
        var expected = TestData.training();

        when(trainings.select(trainer, 1L)).thenReturn(Optional.of(expected));

        assertSame(expected, facade.selectTraining(trainer, 1L).orElseThrow());
    }

    @Test
    void traineeTrainingSearchDelegates() {
        var criteria = new TraineeTrainingCriteria(null, null, null, null);

        var expected = List.of(new TrainingSummary(
                "Cardio", LocalDate.of(2026, 12, 1), "Cardio",
                Duration.ofMinutes(60), "Jane Smith", "John Smith"));

        when(trainings.getTraineeTrainings(trainee, trainee.username(), criteria))
                .thenReturn(expected);

        assertEquals(expected,
                facade.getTraineeTrainings(trainee, trainee.username(), criteria));
    }

    @Test
    void trainerTrainingSearchDelegates() {
        var criteria = new TrainerTrainingCriteria(null, null, null);

        when(trainings.getTrainerTrainings(trainer, trainer.username(), criteria))
                .thenReturn(List.of());

        assertTrue(facade.getTrainerTrainings(trainer, trainer.username(), criteria).isEmpty());

        verify(trainings).getTrainerTrainings(trainer, trainer.username(), criteria);
    }

    @Test
    void assignmentsDelegate() {
        var list = List.of(TestData.trainer());
        var assignment = new TrainerAssignmentRequest(Set.of(trainer.username()));

        when(trainees.getUnassignedTrainers(trainee, trainee.username())).thenReturn(list);
        when(trainees.updateTrainers(trainee, trainee.username(), assignment)).thenReturn(list);

        assertSame(list, facade.getUnassignedTrainers(trainee, trainee.username()));
        assertSame(list, facade.updateTraineeTrainers(trainee, trainee.username(), assignment));
    }

    @Test
    void catalogDelegatesToUseCase() {
        var expected = List.of(TestData.type());

        when(types.getTrainingTypes(trainee)).thenReturn(expected);

        assertEquals(expected, facade.getTrainingTypes(trainee));

        verify(types).getTrainingTypes(trainee);
    }

    @Test
    void loginDelegatesToUseCase() {
        var expected = new AccessToken("test-token", 900);

        when(loginUseCase.login("Test.User", "TestPass123")).thenReturn(expected);

        assertSame(expected, facade.login("Test.User", "TestPass123"));
    }

    @Test
    void registerTraineeDelegates() {
        var entity = TestData.trainee();

        var expected = new RegistrationResult(
                "John.Smith", "TestPass12", new AccessToken("test-token", 900));

        when(registration.registerTrainee(entity)).thenReturn(expected);

        assertSame(expected, facade.registerTrainee(entity));
    }

    @Test
    void registerTrainerDelegates() {
        var entity = TestData.trainer();

        var expected = new RegistrationResult(
                "Jane.Smith", "TestPass12", new AccessToken("test-token", 900));

        when(registration.registerTrainer(entity)).thenReturn(expected);

        assertSame(expected, facade.registerTrainer(entity));
    }

    @Test
    void authenticatedPasswordChangeDelegates() {
        facade.changePassword(trainee, "CurrentPass123!", "NewPass123!");

        verify(passwordChange).changePassword(
                trainee, "CurrentPass123!", "NewPass123!");
    }

    @Test
    void reactivationDelegatesToUseCase() {
        facade.reactivate(trainee.username(), PASSWORD);

        verify(reactivation).reactivate(trainee.username(), PASSWORD);
    }

    @Test
    void logoutDelegatesToUseCase() {
        String tokenId = "test-token-id";
        Instant expiresAt = Instant.parse("2026-12-24T12:00:00Z");

        facade.logout(tokenId, expiresAt);

        verify(logout).logout(tokenId, expiresAt);
    }
}