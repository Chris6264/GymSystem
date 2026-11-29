package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

@Repository
public class TrainerDaoImpl implements TrainerDao {

    private Map<Long, Trainer> storage;

    @Autowired
    public void setStorage(@Qualifier("trainerStorage") Map<Long, Trainer> storage) {
        this.storage = storage;
    }

    @Override
    public Trainer create(Trainer trainer) {
        if(storage.putIfAbsent(trainer.getTrainerId(),trainer) != null) {
            throw new IllegalArgumentException("Trainer already exists");
        }

        return trainer;
    }

    @Override
    public Trainer update(Trainer trainer) {
        if (storage.replace(trainer.getTrainerId(),trainer) == null){
            throw new IllegalArgumentException("Trainer not found");
        }

        return trainer;
    }

    @Override
    public Optional<Trainer> select(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public boolean existsByUsername(String username) {
        return storage.values()
                .stream()
                .anyMatch(trainer -> username.equals(trainer.getUserName()));
    }
}
