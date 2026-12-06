package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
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
class TrainingServiceTest {
    @Mock TrainingDao trainingDao;
    @Mock TrainerDao trainerDao;
    @Mock TraineeDao traineeDao;
    @Mock AuthenticationGuard authenticationGuard;
    @InjectMocks TrainingService service;
    private final AuthenticationRequest request = new AuthenticationRequest("Jane.Smith", "Password12");
    private final TrainingCreationRequest creation = new TrainingCreationRequest("John.Smith", "Cardio", 1L, LocalDate.of(2026,12,1), Duration.ofHours(1));
    private final TraineeTrainingCriteria traineeCriteria = new TraineeTrainingCriteria(null,null,null,null);
    private final TrainerTrainingCriteria trainerCriteria = new TrainerTrainingCriteria(null,null,null);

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
            assertEquals(creation.trainingTypeId(),t.getTrainingType().getTrainingTypeId());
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
        assertThrows(NullPointerException.class,()->service.create(request,null)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsBlankTraineeUsername() {
        var c = new TrainingCreationRequest(" ","Cardio",1L,creation.trainingDate(),creation.trainingDuration());
        assertThrows(IllegalArgumentException.class,()->service.create(request,c)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsMissingTrainer() {
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,()->service.create(request,creation)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsMissingTrainee() {
        when(trainerDao.selectByUsername(request.username())).thenReturn(Optional.of(TestData.trainer()));
        when(traineeDao.selectByUsername(creation.traineeUsername())).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,()->service.create(request,creation)); verifyNoInteractions(trainingDao);
    }
    @Test void createRejectsInvalidDuration() {
        participants(); var c = new TrainingCreationRequest(creation.traineeUsername(),"Cardio",1L,creation.trainingDate(),Duration.ZERO);
        assertThrows(IllegalArgumentException.class,()->service.create(request,c)); verifyNoInteractions(trainingDao);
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
        assertThrows(IllegalArgumentException.class,()->service.select(request,0L)); verifyNoInteractions(trainingDao);
    }
    @Test void selectRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireUser(request);
        assertThrows(AuthenticationException.class,()->service.select(request,1L)); verifyNoInteractions(trainingDao,trainerDao,traineeDao);
    }
    @Test void traineeSearchDelegatesAfterAuthentication() {
        List<Training> result=List.of(TestData.training()); when(trainingDao.findByTraineeUsername(request.username(),traineeCriteria)).thenReturn(result);
        assertEquals(result,service.getTraineeTrainings(request,traineeCriteria));
        InOrder order=inOrder(authenticationGuard,trainingDao); order.verify(authenticationGuard).requireTrainee(request); order.verify(trainingDao).findByTraineeUsername(request.username(),traineeCriteria);
    }
    @Test void trainerSearchDelegatesAfterAuthentication() {
        when(trainingDao.findByTrainerUsername(request.username(),trainerCriteria)).thenReturn(List.of());
        assertTrue(service.getTrainerTrainings(request,trainerCriteria).isEmpty());
        InOrder order=inOrder(authenticationGuard,trainingDao); order.verify(authenticationGuard).requireTrainer(request); order.verify(trainingDao).findByTrainerUsername(request.username(),trainerCriteria);
    }
    @Test void traineeSearchRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(request);
        assertThrows(AuthenticationException.class,()->service.getTraineeTrainings(request,traineeCriteria)); verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainer(request);
        assertThrows(AuthenticationException.class,()->service.getTrainerTrainings(request,trainerCriteria)); verifyNoInteractions(trainingDao);
    }
    @Test void traineeSearchRejectsInvalidCriteria() {
        assertThrows(IllegalArgumentException.class,()->service.getTraineeTrainings(request,new TraineeTrainingCriteria(null,null,null,0L))); verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsInvalidCriteria() {
        assertThrows(IllegalArgumentException.class,()->service.getTrainerTrainings(request,new TrainerTrainingCriteria(null,null," "))); verifyNoInteractions(trainingDao);
    }


    @Test void createRejectsNullTraineeUsername() {
        var c = new TrainingCreationRequest(null, "Cardio", 1L, creation.trainingDate(), creation.trainingDuration());
        assertThrows(IllegalArgumentException.class, () -> service.create(request,c));
        verifyNoInteractions(trainingDao);
    }
    @Test void traineeSearchRejectsNullCriteria() {
        assertThrows(NullPointerException.class, () -> service.getTraineeTrainings(request,null));
        verifyNoInteractions(trainingDao);
    }
    @Test void trainerSearchRejectsNullCriteria() {
        assertThrows(NullPointerException.class, () -> service.getTrainerTrainings(request,null));
        verifyNoInteractions(trainingDao);
    }

}
