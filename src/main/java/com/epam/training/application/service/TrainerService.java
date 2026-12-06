package com.epam.training.application.service;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TrainerValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Service
@Transactional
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
    public ProfileCreationResult<Trainer> create(Trainer trainer) {

        log.debug("Trainer creation requested");

        TrainerValidationService.validateForCreation(trainer);

        String initialPassword = userCredentialsService.generateCredentials(trainer);

        Trainer createdTrainer = trainerDao.create(trainer);

        createdTrainer.setPassword(null);

        log.debug("Trainer created. Trainer ID: {}", createdTrainer.getTrainerId());

        return new ProfileCreationResult<>(createdTrainer, initialPassword);
    }

    @Override
    public Trainer update(Trainer trainer) {

        log.debug("Trainer update requested");

        TrainerValidationService.validateForUpdate(trainer);

        Trainer existingTrainer = trainerDao
                .select(trainer.getTrainerId())
                .orElseThrow(() -> {

                    log.warn("Cannot update trainer. ID: {} not found", trainer.getTrainerId());

                    return new IllegalArgumentException("Trainer not found");
                });

        userCredentialsService.updateCredentials(existingTrainer, trainer);

        trainer.setUserId(existingTrainer.getUserId());

        Trainer updatedTrainer = trainerDao.update(trainer);

        log.debug("Trainer updated. ID: {}", updatedTrainer.getTrainerId());

        return updatedTrainer;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainer> select(Long id) {

        log.debug("Searching trainer. ID: {}", id);

        IdValidationService.validateId(id, "Trainer ID");

        Optional<Trainer> trainer = trainerDao.select(id);

        log.debug("Trainer search completed. ID: {}, found: {}", id, trainer.isPresent());

        return trainer;
    }
}