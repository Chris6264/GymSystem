package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainerValidationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TrainerService implements TrainerUseCase {
    private TrainerDao trainerDao;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Override
    public Trainer create(Trainer trainer) {
        TrainerValidationService.validateTrainer(trainer);
        return trainerDao.create(trainer);
    }

    @Override
    public Trainer update(Trainer trainer) {
        TrainerValidationService.validateTrainer(trainer);
        return trainerDao.update(trainer);
    }

    @Override
    public Optional<Trainer> select(Long id) {
        IdValidationService.validateId(id, "Trainer ID");
        return trainerDao.select(id);
    }
}
