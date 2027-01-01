package com.epam.training.application.facade;

import com.epam.training.application.dto.*;
import com.epam.training.application.port.in.*;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@AllArgsConstructor
public class GymFacade {

    private final TraineeUseCase traineeUseCase;
    private final TrainerUseCase trainerUseCase;
    private final TrainingUseCase trainingUseCase;
    private final TrainingTypeUseCase trainingTypeUseCase;
    private final LoginUseCase loginUseCase;
    private final RegistrationUseCase registrationUseCase;
    private final PasswordChangeUseCase passwordChangeUseCase;
    private final ReactivationUseCase reactivationUseCase;
    private final LogoutUseCase logoutUseCase;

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

    public AccessToken login(String username, String password) {
        return loginUseCase.login(username, password);
    }

    public RegistrationResult registerTrainee(Trainee trainee) { return registrationUseCase.registerTrainee(trainee); }

    public RegistrationResult registerTrainer(Trainer trainer) { return registrationUseCase.registerTrainer(trainer); }

    public void changePassword(AuthenticatedUser user, String currentPassword, String newPassword) {
        passwordChangeUseCase.changePassword(user, currentPassword, newPassword);
    }

    public void reactivate(String username, String password) { reactivationUseCase.reactivate(username, password); }

    public void logout(String tokenId, Instant expiresAt) { logoutUseCase.logout(tokenId, expiresAt); }
}