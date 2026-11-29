package com.epam.training.application.service;

import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainerValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Slf4j
@Service
public class TrainerService implements TrainerUseCase {

    private TrainerDao trainerDao;
    private UserCredentialsService userCredentialsService;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Override
    public Trainer create(Trainer trainer) {
        log.debug("Trainer creation requested");

        TrainerValidationService.validateTrainer(trainer);

        userCredentialsService.generateCredentials(trainer);

        Trainer createdTrainer = trainerDao.create(trainer);

        log.info("Trainer created successfully. ID: {}", createdTrainer.getTrainerId());

        return createdTrainer;
    }

    @Override
    public Trainer update(Trainer trainer) {
        log.debug("Trainer update requested");

        TrainerValidationService.validateTrainer(trainer);

        Trainer existingTrainer = trainerDao
                .select(trainer.getTrainerId())
                .orElseThrow(() -> {log.warn("Cannot update trainer. ID: {} not found", trainer.getTrainerId());
                    return new IllegalArgumentException("Trainer not found");
                });

        userCredentialsService.updateCredentials(existingTrainer, trainer);

        trainer.setUserId(existingTrainer.getUserId());

        Trainer updatedTrainer = trainerDao.update(trainer);

        log.info("Trainer updated successfully. ID: {}", updatedTrainer.getTrainerId());

        return updatedTrainer;
    }

    @Override
    public Optional<Trainer> select(Long id) {
        log.debug("Searching trainer. ID: {}", id);

        IdValidationService.validateId(id, "Trainer ID");

        Optional<Trainer> trainer = trainerDao.select(id);

        log.debug("Trainer search completed. ID: {}, found: {}", id, trainer.isPresent());

        return trainer;
    }
}