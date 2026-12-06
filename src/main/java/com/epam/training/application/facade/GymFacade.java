package com.epam.training.application.facade;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.port.in.AuthenticationUseCase;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import org.springframework.stereotype.Component;
import java.util.Optional;

@Component
public class GymFacade {
    private final TraineeUseCase traineeUseCase;
    private final TrainerUseCase trainerUseCase;
    private final TrainingUseCase trainingUseCase;
    private final AuthenticationUseCase authenticationUseCase;

    public GymFacade(TraineeUseCase traineeUseCase, TrainerUseCase trainerUseCase, TrainingUseCase trainingUseCase, AuthenticationUseCase authenticationUseCase) {
        this.traineeUseCase = traineeUseCase;
        this.trainerUseCase = trainerUseCase;
        this.trainingUseCase = trainingUseCase;
        this.authenticationUseCase = authenticationUseCase;
    }

    public ProfileCreationResult createTrainee(Trainee trainee) {
        return traineeUseCase.create(trainee);
    }

    public Trainee updateTrainee(Trainee trainee) {
        return traineeUseCase.update(trainee);
    }

    public void deleteTrainee(Long id) {
        traineeUseCase.delete(id);
    }

    public Optional<Trainee> selectTrainee(Long id) {
        return traineeUseCase.select(id);
    }

    public ProfileCreationResult createTrainer(Trainer trainer) {
        return trainerUseCase.create(trainer);
    }

    public Trainer updateTrainer(Trainer trainer) {
        return trainerUseCase.update(trainer);
    }

    public Optional<Trainer> selectTrainer(Long id) {
        return trainerUseCase.select(id);
    }

    public Training createTraining(Training training) {
        return trainingUseCase.create(training);
    }

    public Optional<Training> selectTraining(Long id) {
        return trainingUseCase.select(id);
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
}