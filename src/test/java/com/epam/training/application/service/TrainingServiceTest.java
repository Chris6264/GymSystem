package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Training;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TrainingServiceTest {
    @Mock TrainingDao trainingDao;
    @Mock TrainerDao trainerDao;
    @Mock TraineeDao traineeDao;
    @Mock AuthenticationGuard authenticationGuard;
    @InjectMocks TrainingService service;
    private final AuthenticationRequest request = new AuthenticationRequest("Jane.Smith", "Password12");
    private final TrainingCreationRequest creation = new TrainingCreationRequest("John.Smith", request.username(), "Cardio", LocalDate.of(2026,12,1), Duration.ofHours(1));
    private final TraineeTrainingCriteria traineeCriteria = new TraineeTrainingCriteria(null,null,null,null);
    private final TrainerTrainingCriteria trainerCriteria = new TrainerTrainingCriteria(null,null,null);

    @BeforeEach void authenticate() {
        var authenticated = new AuthenticatedUser(2L, request.username(), UserRole.TRAINER, true);
        when(authenticationGuard.requireTrainer(request)).thenReturn(authenticated);
        when(authenticationGuard.requireUser(request)).thenReturn(authenticated);
    }
    private void participants() {
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.of(TestData.trainer()));
        when(traineeDao.selectByUsername(creation.traineeUsername())).thenReturn(Optional.of(TestData.trainee()));
    }
    @Test void createUsesAuthenticatedTrainerAndResolvedTrainee() {
        participants();
        Training persisted = TestData.training();
        when(trainingDao.create(any(Training.class))).thenAnswer(inv -> {
            Training t = inv.getArgument(0);
            assertNull(t.getTrainingId());
            assertEquals(1L,t.getTrainerId()); assertEquals(1L,t.getTraineeId());
            assertEquals(creation.trainingName(),t.getTrainingName());
            assertEquals(1L,t.getTrainingType().getTrainingTypeId());
            assertEquals(creation.trainingDate(),t.getTrainingDate());
            assertEquals(creation.trainingDuration(),t.getTrainingDuration());
            return persisted;
        });
        assertSame(persisted,service.create(request,creation));
        InOrder order = inOrder(authenticationGuard,trainerDao,traineeDao,trainingDao);
        order.verify(authenticationGuard).requireTrainer(request);
        order.verify(trainerDao).selectByUsername(request.username());
        order.verify(traineeDao).selectByUsername(creation.traineeUsername());
        order.verify(trainingDao).create(any(Training.class));
    }
    @Test void createRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainer(request);
        assertThrows(AuthenticationException.class,()->service.create(request,creation));
        verifyNoInteractions(trainerDao,traineeDao,trainingDao);
    }
    @Test void createRejectsNullRequestBody() {
        assertThrows(ValidationException.class,()->service.create(request,null)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsBlankTraineeUsername() {
        var c = new TrainingCreationRequest(" ",request.username(),"Cardio",creation.trainingDate(),creation.trainingDuration());
        assertThrows(ValidationException.class,()->service.create(request,c)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsMissingTrainer() {
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->service.create(request,creation)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsMissingTrainee() {
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.of(TestData.trainer()));
        when(traineeDao.selectByUsername(creation.traineeUsername())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->service.create(request,creation)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsInvalidDuration() {
        participants(); var c = new TrainingCreationRequest(creation.traineeUsername(),request.username(),"Cardio",creation.trainingDate(),Duration.ZERO);
        assertThrows(ValidationException.class,()->service.create(request,c)); verifyNoInteractions(trainingDao);
    }
    @Test void createPropagatesPersistenceFailure() {
        participants(); when(trainingDao.create(any(Training.class))).thenThrow(new IllegalStateException("DB error"));
        assertThrows(IllegalStateException.class,()->service.create(request,creation));
    }
    @Test void selectAllowsTrainerOwner() {
        Training t = TestData.training(); when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.of(TestData.trainer()));
        assertSame(t,service.select(request,1L).orElseThrow());
        verify(authenticationGuard).requireUser(request); verifyNoInteractions(traineeDao);
    }
    @Test void selectAllowsTraineeOwner() {
        Training t=TestData.training(); when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.empty());
        when(traineeDao.selectByUsername(request.username())).thenReturn(Optional.of(TestData.trainee()));
        assertSame(t,service.select(request,1L).orElseThrow());
    }
    @Test void selectHidesTrainingFromOtherTrainer() {
        Training t=TestData.training(); Trainer other=TestData.trainer(); other.setTrainerId(99L);
        when(trainingDao.select(1L)).thenReturn(Optional.of(t));
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.of(other));
        when(traineeDao.selectByUsername(request.username())).thenReturn(Optional.empty());
        assertTrue(service.select(request,1L).isEmpty());
    }
    @Test void selectHidesTrainingFromOtherTrainee() {
        Trainee other=TestData.trainee(); other.setTraineeId(99L);
        when(trainingDao.select(1L)).thenReturn(Optional.of(TestData.training()));
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.empty());
        when(traineeDao.selectByUsername(request.username())).thenReturn(Optional.of(other));
        assertTrue(service.select(request,1L).isEmpty());
    }
    @Test void selectMissingReturnsEmpty() {
        when(trainingDao.select(1L)).thenReturn(Optional.empty()); assertTrue(service.select(request,1L).isEmpty());
        verifyNoInteractions(trainerDao,traineeDao);
    }
    @Test void selectRejectsInvalidId() {
        assertThrows(ValidationException.class,()->service.select(request,0L)); verifyNoInteractions(trainingDao);
    }
    @Test void selectRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireUser(request);
        assertThrows(AuthenticationException.class,()->service.select(request,1L)); verifyNoInteractions(trainingDao,trainerDao,traineeDao);
    }
    @Test void traineeSearchDelegatesAfterAuthentication() {
        List<TrainingSummary> result=List.of(new TrainingSummary("Cardio",creation.trainingDate(),"Cardio",Duration.ofHours(1),"Jane Smith","John Smith")); when(trainingDao.findByTraineeUsername(request.username(),traineeCriteria)).thenReturn(result);
        assertEquals(result,service.getTraineeTrainings(request,request.username(),traineeCriteria));
        InOrder order=inOrder(authenticationGuard,trainingDao); order.verify(authenticationGuard).requireTrainee(request,request.username()); order.verify(trainingDao).findByTraineeUsername(request.username(),traineeCriteria);
    }
    @Test void trainerSearchDelegatesAfterAuthentication() {
        when(trainingDao.findByTrainerUsername(request.username(),trainerCriteria)).thenReturn(List.of());
        assertTrue(service.getTrainerTrainings(request,request.username(),trainerCriteria).isEmpty());
        InOrder order=inOrder(authenticationGuard,trainingDao); order.verify(authenticationGuard).requireTrainer(request,request.username()); order.verify(trainingDao).findByTrainerUsername(request.username(),trainerCriteria);
    }
    @Test void traineeSearchRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(request,request.username());
        assertThrows(AuthenticationException.class,()->service.getTraineeTrainings(request,request.username(),traineeCriteria)); verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainer(request,request.username());
        assertThrows(AuthenticationException.class,()->service.getTrainerTrainings(request,request.username(),trainerCriteria)); verifyNoInteractions(trainingDao);
    }
    @Test void traineeSearchRejectsInvalidCriteria() {
        assertThrows(ValidationException.class,()->service.getTraineeTrainings(request,request.username(),new TraineeTrainingCriteria(null,null,null,0L))); verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsInvalidCriteria() {
        assertThrows(ValidationException.class,()->service.getTrainerTrainings(request,request.username(),new TrainerTrainingCriteria(null,null," "))); verifyNoInteractions(trainingDao);
    }


    @Test void createRejectsNullTraineeUsername() {
        var c = new TrainingCreationRequest(null, request.username(), "Cardio", creation.trainingDate(), creation.trainingDuration());
        assertThrows(ValidationException.class, () -> service.create(request,c));
        verifyNoInteractions(trainingDao);
    }
    @Test void traineeSearchRejectsNullCriteria() {
        assertThrows(ValidationException.class, () -> service.getTraineeTrainings(request,request.username(),null));
        verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsNullCriteria() {
        assertThrows(ValidationException.class, () -> service.getTrainerTrainings(request,request.username(),null));
        verifyNoInteractions(trainingDao);
    }

    @Test void createRejectsAnotherTrainerBeforePersistence() {
        var c=new TrainingCreationRequest(creation.traineeUsername(),"Another.Trainer",creation.trainingName(),creation.trainingDate(),creation.trainingDuration());
        assertThrows(AuthorizationException.class,()->service.create(request,c)); verifyNoInteractions(trainerDao,traineeDao,trainingDao);
    }
}
