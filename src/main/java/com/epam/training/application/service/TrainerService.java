package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.RegistrationMetrics;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainer;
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
    private TraineeDao traineeDao;
    private UserCredentialsService userCredentialsService;
    private AuthenticationGuard authenticationGuard;
    private UserStatusService userStatusService;
    private RegistrationMetrics registrationMetrics;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setAuthenticationGuard(AuthenticationGuard authenticationGuard) {
        this.authenticationGuard = authenticationGuard;
    }

    @Autowired
    public void setUserStatusService(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @Autowired
    public void setRegistrationMetrics(RegistrationMetrics registrationMetrics) {
        this.registrationMetrics = registrationMetrics;
    }

    @Override
    public ProfileCreationResult<Trainer> create(Trainer trainer) {
        log.debug("Trainer creation requested");

        TrainerValidationService.validateForCreation(trainer);

        String initialPassword = userCredentialsService.generateCredentials(trainer);
        Trainer createdTrainer = trainerDao.create(trainer);

        createdTrainer.setPassword(null);

        registrationMetrics.recordTrainerRegistration();

        log.debug("Trainer created. Trainer ID: {}", createdTrainer.getTrainerId());

        return new ProfileCreationResult<>(createdTrainer, initialPassword);
    }

    @Override
    public TrainerProfile update(AuthenticationRequest request, String username, TrainerProfileUpdate profile) {
        log.debug("Trainer profile update requested");

        authenticationGuard.requireTrainer(request, username);

        if (profile == null) throw new ValidationException("Trainer profile update cannot be null");
        if (profile.active() == null) throw new ValidationException("Active status cannot be null");

        Trainer existing = trainerDao.selectByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));

        Trainer updated = new Trainer(
                existing.getUserId(),
                profile.firstName(),
                profile.lastName(),
                existing.getUserName(),
                existing.getPassword(),
                profile.active(),
                existing.getTrainerId(),
                existing.getSpecialization()
        );

        TrainerValidationService.validateForUpdate(updated);

        Trainer result = trainerDao.update(updated);

        log.debug("Trainer profile update processed. Trainer ID: {}", result.getTrainerId());

        return toProfile(result);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TrainerProfile> select(AuthenticationRequest request, String username) {
        log.debug("Trainer profile selection requested");

        authenticationGuard.requireTrainer(request, username);

        return trainerDao.selectByUsername(username).map(this::toProfile);
    }

    @Override
    public void activate(AuthenticationRequest request, String username) {
        changeStatus(request, username, true);
    }

    @Override
    public void deactivate(AuthenticationRequest request, String username) {
        changeStatus(request, username, false);
    }

    private void changeStatus(AuthenticationRequest request, String username, boolean active) {
        if(active) authenticationGuard.requireTrainerForReactivation(request,username);
        else authenticationGuard.requireTrainer(request, username);

        userStatusService.changeStatus(username, active);
    }

    private TrainerProfile toProfile(Trainer trainer) {
        return new TrainerProfile(
                trainer.getUserName(),
                trainer.getFirstName(),
                trainer.getLastName(),
                trainer.getSpecialization(),
                trainer.isActive(),
                traineeDao.findAssignedByTrainerUsername(trainer.getUserName())
        );
    }
}