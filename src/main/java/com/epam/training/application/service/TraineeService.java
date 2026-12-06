package com.epam.training.application.service;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TraineeValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Service
@Transactional
public class TraineeService implements TraineeUseCase {

    private TraineeDao traineeDao;
    private UserCredentialsService userCredentialsService;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Override
    public ProfileCreationResult<Trainee> create(Trainee trainee) {

        log.debug("Trainee creation requested");

        TraineeValidationService.validateForCreation(trainee);

        String initialPassword = userCredentialsService.generateCredentials(trainee);

        Trainee createdTrainee = traineeDao.create(trainee);

        createdTrainee.setPassword(null);

        log.debug("Trainee created. Trainee ID: {}", createdTrainee.getTraineeId());

        return new ProfileCreationResult<>(createdTrainee, initialPassword);
    }

    @Override
    public Trainee update(Trainee trainee) {

        log.debug("Trainee update requested");

        TraineeValidationService.validateForUpdate(trainee);

        Trainee existingTrainee = traineeDao
                .select(trainee.getTraineeId())
                .orElseThrow(() -> {
                    log.warn("Cannot update trainee. ID: {} not found", trainee.getTraineeId());
                    return new IllegalArgumentException("Trainee not found");
                });

        userCredentialsService.updateCredentials(existingTrainee, trainee);

        trainee.setUserId(existingTrainee.getUserId());

        Trainee updatedTrainee = traineeDao.update(trainee);

        log.debug("Trainee updated. ID: {}", updatedTrainee.getTraineeId());

        return updatedTrainee;
    }

    @Override
    public void delete(Long id) {

        log.debug("Trainee deletion requested. ID: {}", id);

        IdValidationService.validateId(id, "Trainee ID");

        traineeDao.delete(id);

        log.debug("Trainee and associated trainings scheduled for deletion. ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> select(Long id) {

        log.debug("Searching trainee. ID: {}", id);

        IdValidationService.validateId(id, "Trainee ID");

        Optional<Trainee> trainee = traineeDao.select(id);

        log.debug("Trainee search completed. ID: {}, found: {}", id, trainee.isPresent());

        return trainee;
    }
}