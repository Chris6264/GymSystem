package com.epam.training.application.facade;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.port.in.AuthenticationUseCase;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Mock
    private AuthenticationUseCase authenticationService;

    @InjectMocks
    private GymFacade facade;

    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "DemoPass01";
    private static final String NEW_PASSWORD = "NewDemoPass01";

    // Trainee operations

    @Test
    void createTraineeDelegates() {

        Trainee entity = TestData.trainee();

        ProfileCreationResult<Trainee> result =
                new ProfileCreationResult<>(entity, PASSWORD);

        when(traineeService.create(entity))
                .thenReturn(result);

        assertSame(
                result,
                facade.createTrainee(entity)
        );

        verify(traineeService).create(entity);
    }

    @Test
    void updateTraineeDelegates() {

        Trainee entity = TestData.trainee();

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        TraineeProfileUpdate profile =
                new TraineeProfileUpdate(
                        entity.getFirstName(),
                        entity.getLastName(),
                        entity.getDateOfBirth(),
                        entity.getAddress()
                );

        when(traineeService.update(request, profile))
                .thenReturn(entity);

        assertSame(
                entity,
                facade.updateTrainee(request, profile)
        );

        verify(traineeService).update(request, profile);
    }

    @Test
    void selectTraineeDelegates() {

        Trainee entity = TestData.trainee();

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        when(traineeService.select(request))
                .thenReturn(Optional.of(entity));

        assertSame(
                entity,
                facade.selectTrainee(request).orElseThrow()
        );

        verify(traineeService).select(request);
    }

    @Test
    void selectTraineeReturnsEmpty() {

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        when(traineeService.select(request))
                .thenReturn(Optional.empty());

        assertTrue(
                facade.selectTrainee(request).isEmpty()
        );

        verify(traineeService).select(request);
    }

    @Test
    void deleteTraineeDelegates() {
        AuthenticationRequest request = new AuthenticationRequest(USERNAME, PASSWORD);

        facade.deleteTrainee(request);

        verify(traineeService).delete(request);
    }

    // Trainer operations

    @Test
    void createTrainerDelegates() {

        Trainer entity = TestData.trainer();

        ProfileCreationResult<Trainer> result =
                new ProfileCreationResult<>(entity, PASSWORD);

        when(trainerService.create(entity))
                .thenReturn(result);

        assertSame(
                result,
                facade.createTrainer(entity)
        );

        verify(trainerService).create(entity);
    }

    @Test
    void updateTrainerDelegates() {

        Trainer entity = TestData.trainer();

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        TrainerProfileUpdate profile =
                new TrainerProfileUpdate(
                        entity.getFirstName(),
                        entity.getLastName(),
                        entity.getSpecialization().getTrainingTypeId()
                );

        when(trainerService.update(request, profile))
                .thenReturn(entity);

        assertSame(
                entity,
                facade.updateTrainer(request, profile)
        );

        verify(trainerService).update(request, profile);
    }

    @Test
    void selectTrainerDelegates() {

        Trainer entity = TestData.trainer();

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        when(trainerService.select(request))
                .thenReturn(Optional.of(entity));

        assertSame(
                entity,
                facade.selectTrainer(request).orElseThrow()
        );

        verify(trainerService).select(request);
    }

    @Test
    void selectTrainerReturnsEmpty() {

        AuthenticationRequest request =
                new AuthenticationRequest(USERNAME, PASSWORD);

        when(trainerService.select(request))
                .thenReturn(Optional.empty());

        assertTrue(
                facade.selectTrainer(request).isEmpty()
        );

        verify(trainerService).select(request);
    }

    // Training operations

    @Test
    void createTrainingDelegates() {

        Training entity = TestData.training();

        when(trainingService.create(entity))
                .thenReturn(entity);

        assertSame(
                entity,
                facade.createTraining(entity)
        );

        verify(trainingService).create(entity);
    }

    @Test
    void selectTrainingDelegates() {

        Training entity = TestData.training();

        when(trainingService.select(1L))
                .thenReturn(Optional.of(entity));

        assertSame(
                entity,
                facade.selectTraining(1L).orElseThrow()
        );

        verify(trainingService).select(1L);
    }

    // Authentication operations

    @Test
    void authenticateTrainerDelegates() {

        when(authenticationService.authenticateTrainer(
                USERNAME, PASSWORD
        )).thenReturn(true);

        assertTrue(
                facade.authenticateTrainer(USERNAME, PASSWORD)
        );

        verify(authenticationService)
                .authenticateTrainer(USERNAME, PASSWORD);
    }

    @Test
    void authenticateTrainerReturnsFalse() {

        when(authenticationService.authenticateTrainer(
                USERNAME, PASSWORD
        )).thenReturn(false);

        assertFalse(
                facade.authenticateTrainer(USERNAME, PASSWORD)
        );

        verify(authenticationService)
                .authenticateTrainer(USERNAME, PASSWORD);
    }

    @Test
    void authenticateTraineeDelegates() {

        when(authenticationService.authenticateTrainee(
                USERNAME, PASSWORD
        )).thenReturn(true);

        assertTrue(
                facade.authenticateTrainee(USERNAME, PASSWORD)
        );

        verify(authenticationService)
                .authenticateTrainee(USERNAME, PASSWORD);
    }

    @Test
    void authenticateTraineeReturnsFalse() {

        when(authenticationService.authenticateTrainee(
                USERNAME, PASSWORD
        )).thenReturn(false);

        assertFalse(
                facade.authenticateTrainee(USERNAME, PASSWORD)
        );

        verify(authenticationService)
                .authenticateTrainee(USERNAME, PASSWORD);
    }

    // Password change operations

    @Test
    void changeTrainerPasswordDelegates() {

        facade.changeTrainerPassword(
                USERNAME,
                PASSWORD,
                NEW_PASSWORD
        );

        verify(authenticationService).changeTrainerPassword(
                USERNAME,
                PASSWORD,
                NEW_PASSWORD
        );
    }

    @Test
    void changeTraineePasswordDelegates() {

        facade.changeTraineePassword(
                USERNAME,
                PASSWORD,
                NEW_PASSWORD
        );

        verify(authenticationService).changeTraineePassword(
                USERNAME,
                PASSWORD,
                NEW_PASSWORD
        );
    }
}