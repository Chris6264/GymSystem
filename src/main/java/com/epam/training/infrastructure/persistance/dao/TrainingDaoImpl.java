package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

@Repository
public class TrainingDaoImpl implements TrainingDao {

    private Map<Long, Training> storage;

    @Autowired
    public void setStorage(@Qualifier("trainingStorage") Map<Long, Training> storage) {
        this.storage = storage;
    }

    @Override
    public Training create(Training training) {
        Long id = generateId();
        if(storage.putIfAbsent(id,training) != null) {
            throw new IllegalArgumentException("Training already exists");
        }

        return training;
    }

    @Override
    public Optional<Training> select(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    private Long generateId(){
        return storage.keySet()
                .stream()
                .max(Long::compareTo)
                .orElse(0L) + 1L;
    }
}