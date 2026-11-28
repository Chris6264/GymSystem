package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainingValidationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TrainingService implements TrainingUseCase {
    private TrainingDao trainingDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Override
    public Training create(Training training) {
        TrainingValidationService.validateTraining(training);
        return trainingDao.create(training);
    }

    @Override
    public Optional<Training> select(Long id) {
        IdValidationService.validateId(id, "Training ID");
        return trainingDao.select(id);
    }
}
