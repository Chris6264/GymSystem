package com.epam.training.application.service;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.application.port.out.TrainingMetrics;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.UserRole;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    @Mock TrainingDao trainingDao;
    @Mock TrainerDao trainerDao;
    @Mock TraineeDao traineeDao;
    @Mock AuthenticationGuard authenticationGuard;
    @Mock TrainingMetrics trainingMetrics;

    @InjectMocks TrainingService service;

    private final AuthenticatedUser user = new AuthenticatedUser(2L, "Jane.Smith", UserRole.TRAINER, true);
    private final AuthenticatedUser traineeUser = new AuthenticatedUser(1L, "John.Smith", UserRole.TRAINEE, true);
    private final TrainingCreationRequest creation = new TrainingCreationRequest("John.Smith", user.username(), "Cardio", LocalDate.of(2026, 12, 1), Duration.ofHours(1));
    private final TraineeTrainingCriteria traineeCriteria = new TraineeTrainingCriteria(null, null, null, null);
    private final TrainerTrainingCriteria trainerCriteria = new TrainerTrainingCriteria(null, null, null);

    private void participants() {
        when(trainerDao.selectByUsername(user.username())).thenReturn(Optional.of(TestData.trainer()));
        when(traineeDao.selectByUsername(creation.traineeUsername())).thenReturn(Optional.of(TestData.trainee()));
    }

    @Test
    void createUsesAuthenticatedTrainerAndResolvedTrainee() {
        participants();

        Training persisted = TestData.training();

        when(trainingDao.create(any(Training.class))).thenAnswer(inv -> {
            Training t = inv.getArgument(0);

            assertNull(t.getTrainingId());
            assertEquals(1L, t.getTrainerId());
            assertEquals(1L, t.getTraineeId());
            assertEquals(creation.trainingName(), t.getTrainingName());
            assertEquals(1L, t.getTrainingType().getTrainingTypeId());
            assertEquals(creation.trainingDate(), t.getTrainingDate());
            assertEquals(creation.trainingDuration(), t.getTrainingDuration());

            return persisted;
        });

        assertSame(persisted, service.create(user, creation));

        InOrder order = inOrder(authenticationGuard, trainerDao, traineeDao, trainingDao, trainingMetrics);

        order.verify(authenticationGuard).requireTrainer(user);
        order.verify(trainerDao).selectByUsername(user.username());
        order.verify(traineeDao).selectByUsername(creation.traineeUsername());
        order.verify(trainingDao).create(any(Training.class));
        order.verify(trainingMetrics).recordCreation(longThat(duration -> duration >= 0), eq(true));

        verifyNoMoreInteractions(trainingMetrics);
    }

    @Test
    void createRejectsUnauthenticatedUser() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainer(user);

        assertThrows(AuthenticationException.class, () -> service.create(user, creation));

        verifyNoInteractions(trainerDao, traineeDao, trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsTraineeBeforePersistence() {
        doThrow(new AuthorizationException("TRAINER permissions required"))
                .when(authenticationGuard).requireTrainer(traineeUser);

        assertThrows(AuthorizationException.class, () -> service.create(traineeUser, creation));

        verifyNoInteractions(trainingDao, trainerDao, traineeDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsNullRequestBody() {
        assertThrows(ValidationException.class, () -> service.create(user, null));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsBlankTraineeUsername() {
        var c = new TrainingCreationRequest(" ", user.username(), "Cardio", creation.trainingDate(), creation.trainingDuration());

        assertThrows(ValidationException.class, () -> service.create(user, c));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsMissingTrainer() {
        when(trainerDao.selectByUsername(user.username())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.create(user, creation));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsMissingTrainee() {
        when(trainerDao.selectByUsername(user.username())).thenReturn(Optional.of(TestData.trainer()));
        when(traineeDao.selectByUsername(creation.traineeUsername())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.create(user, creation));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createRejectsInvalidDuration() {
        participants();

        var c = new TrainingCreationRequest(creation.traineeUsername(), user.username(), "Cardio", creation.trainingDate(), Duration.ZERO);

        assertThrows(ValidationException.class, () -> service.create(user, c));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void createPropagatesPersistenceFailure() {
        participants();

        when(trainingDao.create(any(Training.class))).thenThrow(new IllegalStateException("DB error"));

        assertThrows(IllegalStateException.class, () -> service.create(user, creation));

        verifyFailureMetric();
    }

    @Test
    void selectAllowsTrainerOwner() {
        Training t = TestData.training();

        when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(user.username())).thenReturn(Optional.of(TestData.trainer()));

        assertSame(t, service.select(user, 1L).orElseThrow());

        verify(authenticationGuard).requireUser(user);
        verifyNoInteractions(traineeDao, trainingMetrics);
    }

    @Test
    void selectAllowsTraineeOwner() {
        Training t = TestData.training();

        when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(traineeUser.username())).thenReturn(Optional.empty());
        when(traineeDao.selectByUsername(traineeUser.username())).thenReturn(Optional.of(TestData.trainee()));

        assertSame(t, service.select(traineeUser, 1L).orElseThrow());

        verifyNoInteractions(trainingMetrics);
    }

    @Test
    void selectHidesTrainingFromOtherTrainer() {
        Training t = TestData.training();
        Trainer other = TestData.trainer();
        other.setTrainerId(99L);

        when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(user.username())).thenReturn(Optional.of(other));
        when(traineeDao.selectByUsername(user.username())).thenReturn(Optional.empty());

        assertTrue(service.select(user, 1L).isEmpty());

        verifyNoInteractions(trainingMetrics);
    }

    @Test
    void selectHidesTrainingFromOtherTrainee() {
        Trainee other = TestData.trainee();
        other.setTraineeId(99L);

        when(trainingDao.select(1L)).thenReturn(Optional.of(TestData.training()));
        when(trainerDao.selectByUsername(traineeUser.username())).thenReturn(Optional.empty());
        when(traineeDao.selectByUsername(traineeUser.username())).thenReturn(Optional.of(other));

        assertTrue(service.select(traineeUser, 1L).isEmpty());

        verifyNoInteractions(trainingMetrics);
    }

    @Test
    void selectMissingReturnsEmpty() {
        when(trainingDao.select(1L)).thenReturn(Optional.empty());

        assertTrue(service.select(user, 1L).isEmpty());

        verifyNoInteractions(trainerDao, traineeDao, trainingMetrics);
    }

    @Test
    void selectRejectsInvalidId() {
        assertThrows(ValidationException.class, () -> service.select(user, 0L));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void selectRejectsUnauthenticatedUser() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireUser(user);

        assertThrows(AuthenticationException.class, () -> service.select(user, 1L));

        verifyNoInteractions(trainingDao, trainerDao, traineeDao, trainingMetrics);
    }

    @Test
    void traineeSearchDelegatesAfterAuthorization() {
        List<TrainingSummary> result = List.of(new TrainingSummary("Cardio", creation.trainingDate(), "Cardio", Duration.ofHours(1), "Jane Smith", "John Smith"));

        when(trainingDao.findByTraineeUsername(traineeUser.username(), traineeCriteria)).thenReturn(result);

        assertEquals(result, service.getTraineeTrainings(traineeUser, traineeUser.username(), traineeCriteria));

        InOrder order = inOrder(authenticationGuard, trainingDao);

        order.verify(authenticationGuard).requireTrainee(traineeUser, traineeUser.username());
        order.verify(trainingDao).findByTraineeUsername(traineeUser.username(), traineeCriteria);

        verifyNoInteractions(trainingMetrics);
    }

    @Test
    void trainerSearchDelegatesAfterAuthorization() {
        when(trainingDao.findByTrainerUsername(user.username(), trainerCriteria)).thenReturn(List.of());

        assertTrue(service.getTrainerTrainings(user, user.username(), trainerCriteria).isEmpty());

        InOrder order = inOrder(authenticationGuard, trainingDao);

        order.verify(authenticationGuard).requireTrainer(user, user.username());
        order.verify(trainingDao).findByTrainerUsername(user.username(), trainerCriteria);

        verifyNoInteractions(trainingMetrics);
    }

    @Test
    void traineeSearchRejectsUnauthenticatedUser() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(traineeUser, traineeUser.username());

        assertThrows(AuthenticationException.class, () -> service.getTraineeTrainings(traineeUser, traineeUser.username(), traineeCriteria));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void trainerSearchRejectsUnauthenticatedUser() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainer(user, user.username());

        assertThrows(AuthenticationException.class, () -> service.getTrainerTrainings(user, user.username(), trainerCriteria));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void traineeSearchRejectsInvalidCriteria() {
        assertThrows(ValidationException.class, () -> service.getTraineeTrainings(traineeUser, traineeUser.username(), new TraineeTrainingCriteria(null, null, null, 0L)));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void trainerSearchRejectsInvalidCriteria() {
        assertThrows(ValidationException.class, () -> service.getTrainerTrainings(user, user.username(), new TrainerTrainingCriteria(null, null, " ")));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void createRejectsNullTraineeUsername() {
        var c = new TrainingCreationRequest(null, user.username(), "Cardio", creation.trainingDate(), creation.trainingDuration());

        assertThrows(ValidationException.class, () -> service.create(user, c));

        verifyNoInteractions(trainingDao);
        verifyFailureMetric();
    }

    @Test
    void traineeSearchRejectsNullCriteria() {
        assertThrows(ValidationException.class, () -> service.getTraineeTrainings(traineeUser, traineeUser.username(), null));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void trainerSearchRejectsNullCriteria() {
        assertThrows(ValidationException.class, () -> service.getTrainerTrainings(user, user.username(), null));

        verifyNoInteractions(trainingDao, trainingMetrics);
    }

    @Test
    void createRejectsAnotherTrainerBeforePersistence() {
        var c = new TrainingCreationRequest(creation.traineeUsername(), "Another.Trainer", creation.trainingName(), creation.trainingDate(), creation.trainingDuration());

        assertThrows(AuthorizationException.class, () -> service.create(user, c));

        verifyNoInteractions(trainerDao, traineeDao, trainingDao);
        verifyFailureMetric();
    }

    private void verifyFailureMetric() {
        verify(trainingMetrics).recordCreation(longThat(duration -> duration >= 0), eq(false));
        verifyNoMoreInteractions(trainingMetrics);
    }
}
