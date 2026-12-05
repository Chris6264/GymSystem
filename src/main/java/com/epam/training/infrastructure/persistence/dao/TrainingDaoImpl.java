package com.epam.training.infrastructure.persistence.dao;

import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Repository
public class TrainingDaoImpl implements TrainingDao {

    private Map<Long, Training> storage;

    @Autowired
    public void setStorage(@Qualifier("trainingStorage") Map<Long, Training> storage) { this.storage = storage; }

    @Override
    public Training create(Training training) {
        Long id = training.getTrainingId();

        if (storage.putIfAbsent(id, training) != null) {
            log.warn("Training already exists. ID: {}", id);
            throw new IllegalArgumentException("Training already exists");
        }

        return training;
    }

    @Override
    public Optional<Training> select(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public void deleteByTraineeId(Long traineeId) {
        storage.values().removeIf(training -> Objects.equals(training.getTraineeId(),traineeId));
    }
}