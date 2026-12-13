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

    public TraineeProfile updateTrainee(AuthenticationRequest request, TraineeProfileUpdate profile) {
        return traineeUseCase.update(request, profile);
    }

    public Optional<TraineeProfile> selectTrainee(AuthenticationRequest request) {
        return traineeUseCase.select(request);
    }

    public void deleteTrainee(AuthenticationRequest request) {traineeUseCase.delete(request);}

    public ProfileCreationResult<Trainer> createTrainer(Trainer trainer) {
        return trainerUseCase.create(trainer);
    }

    public TrainerProfile updateTrainer(AuthenticationRequest request, TrainerProfileUpdate profile) {
        return trainerUseCase.update(request, profile);
    }

    public Optional<TrainerProfile> selectTrainer(AuthenticationRequest request) {
        return trainerUseCase.select(request);
    }

    public Optional<Training> selectTraining(AuthenticationRequest request, Long trainingId) {
        return trainingUseCase.select(request, trainingId);
    }

    public Training createTraining(AuthenticationRequest request, TrainingCreationRequest training) {
        return trainingUseCase.create(request, training);
    }

    public AuthenticatedUser authenticate(String username, String password){
        return authenticationUseCase.authenticate(username,password);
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

    public void activateTrainer(AuthenticationRequest request) {
        trainerUseCase.activate(request);
    }

    public void deactivateTrainer(AuthenticationRequest request) {
        trainerUseCase.deactivate(request);
    }

    public void activateTrainee(AuthenticationRequest request) {
        traineeUseCase.activate(request);
    }

    public void deactivateTrainee(AuthenticationRequest request) {
        traineeUseCase.deactivate(request);
    }

    public List<TrainingSummary> getTraineeTrainings(AuthenticationRequest request, TraineeTrainingCriteria criteria) {
        return trainingUseCase.getTraineeTrainings(request, criteria);
    }

    public List<TrainingSummary> getTrainerTrainings(AuthenticationRequest request, TrainerTrainingCriteria criteria) {
        return trainingUseCase.getTrainerTrainings(request, criteria);
    }

    public List<Trainer> getUnassignedTrainers(AuthenticationRequest request) {
        return traineeUseCase.getUnassignedTrainers(request);
    }

    public List<Trainer> updateTraineeTrainers(AuthenticationRequest request, TrainerAssignmentRequest assignment) {
        return traineeUseCase.updateTrainers(request, assignment);
    }

    public List<TrainingType> getTrainingTypes(AuthenticationRequest request) {
        return trainingTypeUseCase.getTrainingTypes(request);
    }
}