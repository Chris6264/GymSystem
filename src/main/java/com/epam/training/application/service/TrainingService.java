package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainingUseCase;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TrainingService implements TrainingUseCase {
    private TrainingDao trainingDao;

    @Autowired
    public void setTrainingDao(@Qualifier("trainingDaoImpl") TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Override
    public Training create(Training training) {
        return null;
    }

    @Override
    public Optional<Training> select(Long id) {
        return Optional.empty();
    }
}
