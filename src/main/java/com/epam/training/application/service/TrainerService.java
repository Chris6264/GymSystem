package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TrainerService implements TrainerUseCase {
    private TrainerDao trainerDao;

    @Autowired
    public void setTrainerDao(@Qualifier("trainerDaoImpl") TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Override
    public Trainer create(Trainer trainer) {
        return null;
    }

    @Override
    public Trainer update(Trainer trainer) {
        return null;
    }

    @Override
    public Optional<Trainer> select(Long id) {
        return Optional.empty();
    }
}
