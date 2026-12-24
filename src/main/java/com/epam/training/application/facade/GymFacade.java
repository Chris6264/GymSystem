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

    public TraineeProfile updateTrainee(AuthenticatedUser user, String username, TraineeProfileUpdate profile) {
        return traineeUseCase.update(user, username, profile);
    }

    public Optional<TraineeProfile> selectTrainee(AuthenticatedUser user, String username) {
        return traineeUseCase.select(user, username);
    }

    public void deleteTrainee(AuthenticatedUser user, String username) {
        traineeUseCase.delete(user, username);
    }

    public ProfileCreationResult<Trainer> createTrainer(Trainer trainer) {
        return trainerUseCase.create(trainer);
    }

    public TrainerProfile updateTrainer(AuthenticatedUser user, String username, TrainerProfileUpdate profile) {
        return trainerUseCase.update(user, username, profile);
    }

    public Optional<TrainerProfile> selectTrainer(AuthenticatedUser user, String username) {
        return trainerUseCase.select(user, username);
    }

    public Optional<Training> selectTraining(AuthenticatedUser user, Long trainingId) {
        return trainingUseCase.select(user, trainingId);
    }

    public Training createTraining(AuthenticatedUser user, TrainingCreationRequest training) {
        return trainingUseCase.create(user, training);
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

    public void activateTrainer(AuthenticatedUser user, String username) {
        trainerUseCase.activate(user, username);
    }

    public void deactivateTrainer(AuthenticatedUser user, String username) {
        trainerUseCase.deactivate(user, username);
    }

    public void activateTrainee(AuthenticatedUser user, String username) {
        traineeUseCase.activate(user, username);
    }

    public void deactivateTrainee(AuthenticatedUser user, String username) {
        traineeUseCase.deactivate(user, username);
    }

    public List<TrainingSummary> getTraineeTrainings(AuthenticatedUser user, String username, TraineeTrainingCriteria criteria) {
        return trainingUseCase.getTraineeTrainings(user, username, criteria);
    }

    public List<TrainingSummary> getTrainerTrainings(AuthenticatedUser user, String username, TrainerTrainingCriteria criteria) {
        return trainingUseCase.getTrainerTrainings(user, username, criteria);
    }

    public List<Trainer> getUnassignedTrainers(AuthenticatedUser user, String username) {
        return traineeUseCase.getUnassignedTrainers(user, username);
    }

    public List<Trainer> updateTraineeTrainers(AuthenticatedUser user, String username, TrainerAssignmentRequest assignment) {
        return traineeUseCase.updateTrainers(user, username, assignment);
    }

    public List<TrainingType> getTrainingTypes(AuthenticatedUser user) {
        return trainingTypeUseCase.getTrainingTypes(user);
    }
}