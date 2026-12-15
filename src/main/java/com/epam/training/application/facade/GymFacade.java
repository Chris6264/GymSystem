package com.epam.training.application.facade;

import com.epam.training.application.dto.*;
import com.epam.training.application.port.in.*;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;

@Component
public class GymFacade {
    private final TraineeUseCase traineeUseCase;
    private final TrainerUseCase trainerUseCase;
    private final TrainingUseCase trainingUseCase;
    private final AuthenticationUseCase authenticationUseCase;
    private final TrainingTypeUseCase trainingTypeUseCase;

    public GymFacade(TraineeUseCase traineeUseCase, TrainerUseCase trainerUseCase, TrainingUseCase trainingUseCase, AuthenticationUseCase authenticationUseCase, TrainingTypeUseCase trainingTypeUseCase) {
        this.traineeUseCase = traineeUseCase;
        this.trainerUseCase = trainerUseCase;
        this.trainingUseCase = trainingUseCase;
        this.authenticationUseCase = authenticationUseCase;
        this.trainingTypeUseCase = trainingTypeUseCase;
    }

    public ProfileCreationResult<Trainee> createTrainee(Trainee trainee) {
        return traineeUseCase.create(trainee);
    }

    public TraineeProfile updateTrainee(AuthenticationRequest request, String username, TraineeProfileUpdate profile) {
        return traineeUseCase.update(request, username, profile);
    }

    public Optional<TraineeProfile> selectTrainee(AuthenticationRequest request, String username) {
        return traineeUseCase.select(request, username);
    }

    public void deleteTrainee(AuthenticationRequest request, String username) {
        traineeUseCase.delete(request, username);
    }

    public ProfileCreationResult<Trainer> createTrainer(Trainer trainer) {
        return trainerUseCase.create(trainer);
    }

    public TrainerProfile updateTrainer(AuthenticationRequest request, String username, TrainerProfileUpdate profile) {
        return trainerUseCase.update(request, username, profile);
    }

    public Optional<TrainerProfile> selectTrainer(AuthenticationRequest request, String username) {
        return trainerUseCase.select(request, username);
    }

    public Optional<Training> selectTraining(AuthenticationRequest request, Long trainingId) {
        return trainingUseCase.select(request, trainingId);
    }

    public Training createTraining(AuthenticationRequest request, TrainingCreationRequest training) {
        return trainingUseCase.create(request, training);
    }

    public AuthenticatedUser authenticate(String username, String password) {
        return authenticationUseCase.authenticate(username, password);
    }

    public void changePassword(String username, String currentPassword, String newPassword) {
        authenticationUseCase.changePassword(username, currentPassword, newPassword);
    }

    public boolean authenticateTrainer(String username, String password) {
        return authenticationUseCase.authenticateTrainer(username, password);
    }

    public boolean authenticateTrainee(String username, String password) {
        return authenticationUseCase.authenticateTrainee(username, password);
    }

    public void changeTrainerPassword(String username, String currentPassword, String newPassword) {
        authenticationUseCase.changeTrainerPassword(username, currentPassword, newPassword);
    }

    public void changeTraineePassword(String username, String currentPassword, String newPassword) {
        authenticationUseCase.changeTraineePassword(username, currentPassword, newPassword);
    }

    public void activateTrainer(AuthenticationRequest request, String username) {
        trainerUseCase.activate(request, username);
    }

    public void deactivateTrainer(AuthenticationRequest request, String username) {
        trainerUseCase.deactivate(request, username);
    }

    public void activateTrainee(AuthenticationRequest request, String username) {
        traineeUseCase.activate(request, username);
    }

    public void deactivateTrainee(AuthenticationRequest request, String username) {
        traineeUseCase.deactivate(request, username);
    }

    public List<TrainingSummary> getTraineeTrainings(AuthenticationRequest request, String username, TraineeTrainingCriteria criteria) {
        return trainingUseCase.getTraineeTrainings(request, username, criteria);
    }

    public List<TrainingSummary> getTrainerTrainings(AuthenticationRequest request, String username, TrainerTrainingCriteria criteria) {
        return trainingUseCase.getTrainerTrainings(request, username, criteria);
    }

    public List<Trainer> getUnassignedTrainers(AuthenticationRequest request, String username) {
        return traineeUseCase.getUnassignedTrainers(request, username);
    }

    public List<Trainer> updateTraineeTrainers(AuthenticationRequest request, String username, TrainerAssignmentRequest assignment) {
        return traineeUseCase.updateTrainers(request, username, assignment);
    }

    public List<TrainingType> getTrainingTypes(AuthenticationRequest request) {
        return trainingTypeUseCase.getTrainingTypes(request);
    }
}