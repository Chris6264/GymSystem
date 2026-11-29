package com.epam.training.application.facade;

import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {
    @Mock
    private TraineeUseCase traineeService;

    @Mock
    private TrainerUseCase trainerService;

    @Mock
    private TrainingUseCase trainingService;

    @InjectMocks
    private GymFacade facade;

    @Test
    void createTraineeDelegates() {
        Trainee entity = TestData.trainee();
        when(traineeService.create(entity)).thenReturn(entity);
        assertSame(entity, facade.createTrainee(entity));
        verify(traineeService).create(entity);
    }

    @Test
    void updateTraineeDelegates() {
        Trainee entity = TestData.trainee();
        when(traineeService.update(entity)).thenReturn(entity);
        assertSame(entity, facade.updateTrainee(entity));
        verify(traineeService).update(entity);
    }

    @Test
    void selectTraineeDelegates() {
        Trainee entity = TestData.trainee();
        when(traineeService.select(1L)).thenReturn(Optional.of(entity));
        assertSame(entity, facade.selectTrainee(1L).orElseThrow());
        verify(traineeService).select(1L);
    }

    @Test
    void deleteTraineeDelegates() {
        facade.deleteTrainee(1L);
        verify(traineeService).delete(1L);
    }

    @Test
    void createTrainerDelegates() {
        Trainer entity = TestData.trainer();
        when(trainerService.create(entity)).thenReturn(entity);
        assertSame(entity, facade.createTrainer(entity));
        verify(trainerService).create(entity);
    }

    @Test
    void updateTrainerDelegates() {
        Trainer entity = TestData.trainer();
        when(trainerService.update(entity)).thenReturn(entity);
        assertSame(entity, facade.updateTrainer(entity));
        verify(trainerService).update(entity);
    }

    @Test
    void selectTrainerDelegates() {
        Trainer entity = TestData.trainer();
        when(trainerService.select(1L)).thenReturn(Optional.of(entity));
        assertSame(entity, facade.selectTrainer(1L).orElseThrow());
        verify(trainerService).select(1L);
    }

    @Test
    void createTrainingDelegates() {
        Training entity = TestData.training();
        when(trainingService.create(entity)).thenReturn(entity);
        assertSame(entity, facade.createTraining(entity));
        verify(trainingService).create(entity);
    }

    @Test
    void selectTrainingDelegates() {
        Training entity = TestData.training();
        when(trainingService.select(1L)).thenReturn(Optional.of(entity));
        assertSame(entity, facade.selectTraining(1L).orElseThrow());
        verify(trainingService).select(1L);
    }
}
