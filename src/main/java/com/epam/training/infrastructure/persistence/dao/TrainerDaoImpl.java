package com.epam.training.infrastructure.persistence.dao;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Repository
public class TrainerDaoImpl implements TrainerDao {

    private Map<Long, Trainer> storage;

    @Autowired
    public void setStorage(@Qualifier("trainerStorage") Map<Long, Trainer> storage) { this.storage = storage; }

    @Override
    public Trainer create(Trainer trainer) {
        Long id = trainer.getTrainerId();

        if (storage.putIfAbsent(id, trainer) != null) {
            log.warn("Trainer already exists. ID: {}", id);
            throw new IllegalArgumentException("Trainer already exists");
        }

        return trainer;
    }

    @Override
    public Trainer update(Trainer trainer) {
        Long id = trainer.getTrainerId();

        if (storage.replace(id, trainer) == null) {
            log.warn("Cannot replace trainer. ID: {} not found", id);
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