package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainingValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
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

    @Autowired
    public void setTrainingDao(@Qualifier("jpaTrainingDao") TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTrainerDao(@Qualifier("jpaTrainerDao") TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(@Qualifier("jpaTraineeDao") TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setAuthenticationGuard(AuthenticationGuard authenticationGuard) {
        this.authenticationGuard = authenticationGuard;
    }

    @Override
    public Training create(AuthenticationRequest request, TrainingCreationRequest creationRequest) {

        log.debug("Training creation requested");

        authenticationGuard.requireTrainer(request);

        Objects.requireNonNull(creationRequest, "Training creation request cannot be null");

        validateTraineeUsername(creationRequest.traineeUsername());

        Trainer trainer = trainerDao
                .selectByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Trainer not found"
                ));

        Trainee trainee = traineeDao
                .selectByUsername(creationRequest.traineeUsername())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Trainee not found"
                ));

        Training training = new Training(
                null,
                trainee.getTraineeId(),
                trainer.getTrainerId(),
                creationRequest.trainingName(),
                new TrainingType(
                        creationRequest.trainingTypeId(),
                        null
                ),
                creationRequest.trainingDate(),
                creationRequest.trainingDuration()
        );

        TrainingValidationService.validateForCreation(training);

        Training result = trainingDao.create(training);

        log.debug("Training created. Training ID: {}, Trainer ID: {}, Trainee ID: {}",
                result.getTrainingId(),
                trainer.getTrainerId(),
                trainee.getTraineeId()
        );

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> select(AuthenticationRequest request, Long trainingId) {

        log.debug("Training selection requested");

        authenticationGuard.requireUser(request);

        IdValidationService.validateId(trainingId, "Training ID");

        Optional<Training> result = trainingDao
                .select(trainingId)
                .filter(training -> belongsToUser(
                        training,
                        request.username()
                ));

        log.debug("Training selection completed. Training ID: {}, found: {}", trainingId, result.isPresent());

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTraineeTrainings(AuthenticationRequest request, TraineeTrainingCriteria criteria) {

        log.debug("Trainee training search requested");

        authenticationGuard.requireTrainee(request);

        TrainingCriteriaValidationService.validate(criteria);

        List<Training> trainings = trainingDao.findByTraineeUsername(request.username(), criteria);

        log.debug("Trainee training search completed. Results: {}", trainings.size());

        return trainings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainerTrainings(AuthenticationRequest request, TrainerTrainingCriteria criteria) {

        log.debug("Trainer training search requested");

        authenticationGuard.requireTrainer(request);

        TrainingCriteriaValidationService.validate(criteria);

        List<Training> trainings = trainingDao.findByTrainerUsername(request.username(), criteria);

        log.debug("Trainer training search completed. Results: {}", trainings.size());

        return trainings;
    }

    private void validateTraineeUsername(String username) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Trainee username cannot be null or blank");
    }

    private boolean belongsToUser(Training training, String username) {
        boolean belongsToTrainer = trainerDao
                .selectByUsername(username)
                .map(trainer -> Objects.equals(
                        trainer.getTrainerId(),
                        training.getTrainerId()
                ))
                .orElse(false);

        if (belongsToTrainer) return true;

        return traineeDao
                .selectByUsername(username)
                .map(trainee -> Objects.equals(trainee.getTraineeId(), training.getTraineeId()))
                .orElse(false);
    }
}