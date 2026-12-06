package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainingValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Service
@Transactional
public class TrainingService implements TrainingUseCase {

    private TrainingDao trainingDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Override
    public Training create(Training training) {

        log.debug("Training creation requested");

        TrainingValidationService.validateForCreation(training);

        Training createdTraining = trainingDao.create(training);

        log.debug("Training created. ID: {}", createdTraining.getTrainingId());

        return createdTraining;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> select(Long id) {

        log.debug("Searching training. ID: {}", id);

        IdValidationService.validateId(id, "Training ID");

        Optional<Training> training = trainingDao.select(id);

        log.debug("Training search completed. ID: {}, found: {}", id, training.isPresent());

        return training;
    }
}