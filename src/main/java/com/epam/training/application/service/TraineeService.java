package com.epam.training.application.service;

import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TraineeValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Slf4j
@Service
public class TraineeService implements TraineeUseCase {

    private TraineeDao traineeDao;
    private TrainingDao trainingDao;
    private UserCredentialsService userCredentialsService;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) { this.traineeDao = traineeDao; }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) { this.trainingDao = trainingDao; }

    @Override
    public Trainee create(Trainee trainee) {
        log.debug("Trainee creation requested");

        TraineeValidationService.validateTrainee(trainee);

        userCredentialsService.generateCredentials(trainee);

        Trainee createdTrainee = traineeDao.create(trainee);

        log.info("Trainee created successfully. ID: {}", createdTrainee.getTraineeId());

        return createdTrainee;
    }

    @Override
    public Trainee update(Trainee trainee) {
        log.debug("Trainee update requested");

        TraineeValidationService.validateTrainee(trainee);

        Trainee existingTrainee = traineeDao
                .select(trainee.getTraineeId())
                .orElseThrow(() -> { log.warn("Cannot update trainee. ID: {} not found", trainee.getTraineeId());
                    return new IllegalArgumentException("Trainee not found");
                });

        userCredentialsService.updateCredentials(existingTrainee, trainee);

        trainee.setUserId(existingTrainee.getUserId());

        Trainee updatedTrainee = traineeDao.update(trainee);

        log.info("Trainee updated successfully. ID: {}", updatedTrainee.getTraineeId());

        return updatedTrainee;
    }

    @Override
    public void delete(Long id) {
        log.debug("Trainee deletion requested. ID: {}", id);

        IdValidationService.validateId(id, "Trainee ID");

        if (traineeDao.select(id).isEmpty()) {
            log.warn("Cannot delete trainee. ID: {} not found", id);
            throw new IllegalArgumentException("Trainee not found");
        }

        trainingDao.deleteByTraineeId(id);

        traineeDao.delete(id);

        log.info("Trainee and associated trainings deleted successfully. ID: {}", id);
    }

    @Override
    public Optional<Trainee> select(Long id) {
        log.debug("Searching trainee. ID: {}", id);

        IdValidationService.validateId(id, "Trainee ID");

        Optional<Trainee> trainee = traineeDao.select(id);

        log.debug("Trainee search completed. ID: {}, found: {}", id, trainee.isPresent());

        return trainee;
    }
}