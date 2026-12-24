package com.epam.training.application.service;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingMetrics;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainingValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@Transactional
public class TrainingService implements TrainingUseCase {

    private TrainingDao trainingDao;
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;
    private AuthenticationGuard authenticationGuard;
    private TrainingMetrics trainingMetrics;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setAuthenticationGuard(AuthenticationGuard authenticationGuard) {
        this.authenticationGuard = authenticationGuard;
    }

    @Autowired
    public void setTrainingMetrics(TrainingMetrics trainingMetrics) {
        this.trainingMetrics = trainingMetrics;
    }

    @Override
    public Training create(AuthenticatedUser user, TrainingCreationRequest creationRequest) {
        long started = System.nanoTime();
        boolean methodSucceeded = false;

        try {
            Training result = createTraining(user, creationRequest);
            methodSucceeded = true;
            return result;
        } finally {
            trainingMetrics.recordCreation(System.nanoTime() - started, methodSucceeded);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> select(AuthenticatedUser user, Long trainingId) {
        log.debug("Training selection requested");

        authenticationGuard.requireUser(user);

        IdValidationService.validateId(trainingId, "Training ID");

        Optional<Training> result = trainingDao.select(trainingId)
                .filter(training -> belongsToUser(training, user.username()));

        log.debug("Training selection completed. Training ID: {}, found: {}", trainingId, result.isPresent());

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingSummary> getTraineeTrainings(AuthenticatedUser user, String username, TraineeTrainingCriteria criteria) {
        log.debug("Trainee training search requested");

        authenticationGuard.requireTrainee(user, username);

        TrainingCriteriaValidationService.validate(criteria);

        List<TrainingSummary> trainings = trainingDao.findByTraineeUsername(username, criteria);

        log.debug("Trainee training search completed. Results: {}", trainings.size());

        return trainings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingSummary> getTrainerTrainings(AuthenticatedUser user, String username, TrainerTrainingCriteria criteria) {
        log.debug("Trainer training search requested");

        authenticationGuard.requireTrainer(user, username);

        TrainingCriteriaValidationService.validate(criteria);

        List<TrainingSummary> trainings = trainingDao.findByTrainerUsername(username, criteria);

        log.debug("Trainer training search completed. Results: {}", trainings.size());

        return trainings;
    }

    private Training createTraining(AuthenticatedUser user, TrainingCreationRequest creationRequest) {
        log.debug("Training creation requested");

        authenticationGuard.requireTrainer(user);

        if (creationRequest == null) throw new ValidationException("Training creation request cannot be null");

        validateUsername(creationRequest.traineeUsername(), "Trainee username");
        validateUsername(creationRequest.trainerUsername(), "Trainer username");

        if (!user.username().equals(creationRequest.trainerUsername())) throw new AuthorizationException("Cannot create training for another trainer");

        Trainer trainer = trainerDao.selectByUsername(creationRequest.trainerUsername()).orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));

        Trainee trainee = traineeDao.selectByUsername(creationRequest.traineeUsername()).orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));

        Training training = new Training(null, trainee.getTraineeId(), trainer.getTrainerId(),
                creationRequest.trainingName(), trainer.getSpecialization(),
                creationRequest.trainingDate(), creationRequest.trainingDuration());

        TrainingValidationService.validateForCreation(training);

        Training result = trainingDao.create(training);

        log.debug("Training created. Training ID: {}, Trainer ID: {}, Trainee ID: {}",
                result.getTrainingId(), trainer.getTrainerId(), trainee.getTraineeId());

        return result;
    }

    private void validateUsername(String username, String fieldName) {
        if (username == null || username.isBlank()) throw new ValidationException(fieldName + " cannot be null or blank");
    }

    private boolean belongsToUser(Training training, String username) {

        boolean belongsToTrainer = trainerDao.selectByUsername(username)
                .map(trainer -> Objects.equals(trainer.getTrainerId(), training.getTrainerId())).orElse(false);

        if (belongsToTrainer) return true;

        return traineeDao.selectByUsername(username)
                .map(trainee -> Objects.equals(trainee.getTraineeId(), training.getTraineeId())).orElse(false);
    }
}