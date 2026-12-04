package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainingValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Slf4j
@Service
public class TrainingService implements TrainingUseCase {

    private TrainingDao trainingDao;
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) { this.trainingDao = trainingDao; }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) { this.trainerDao = trainerDao; }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) { this.traineeDao = traineeDao; }

    @Override
    public Training create(Training training) {
        log.debug("Training creation requested");

        TrainingValidationService.validateTraining(training);

        validateTrainingReferences(training);

        Training createdTraining = trainingDao.create(training);

        log.info("Training created successfully. ID: {}", createdTraining.getTrainingId());

        return createdTraining;
    }

    @Override
    public Optional<Training> select(Long id) {
        log.debug("Searching training. ID: {}", id);

        IdValidationService.validateId(id, "Training ID");

        Optional<Training> training = trainingDao.select(id);

        log.debug("Training search completed. ID: {}, found: {}", id, training.isPresent());

        return training;
    }

    private void validateTrainingReferences(Training training) {
        Long trainerId = training.getTrainerId();
        Long traineeId = training.getTraineeId();

        if (trainerDao.select(trainerId).isEmpty()) {
            log.warn("Training creation rejected. Trainer not found. ID: {}", trainerId);
            throw new IllegalArgumentException("Trainer not found. ID: " + trainerId);
        }

        if (traineeDao.select(traineeId).isEmpty()) {
            log.warn("Training creation rejected. Trainee not found. ID: {}", traineeId);
            throw new IllegalArgumentException("Trainee not found. ID: " + traineeId);
        }
    }
}