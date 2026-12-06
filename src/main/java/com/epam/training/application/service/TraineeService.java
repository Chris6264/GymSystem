package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TraineeValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@Transactional
public class TraineeService implements TraineeUseCase {

    private TraineeDao traineeDao;
    private UserCredentialsService userCredentialsService;
    private AuthenticationGuard authenticationGuard;
    private UserStatusService userStatusService;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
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

    @Override
    public ProfileCreationResult<Trainee> create(Trainee trainee) {

        log.debug("Trainee creation requested");

        TraineeValidationService.validateForCreation(trainee);

        String initialPassword = userCredentialsService.generateCredentials(trainee);

        Trainee createdTrainee = traineeDao.create(trainee);

        createdTrainee.setPassword(null);

        log.debug("Trainee created. Trainee ID: {}", createdTrainee.getTraineeId());

        return new ProfileCreationResult<>(createdTrainee, initialPassword);
    }

    @Override
    public Trainee update(AuthenticationRequest request, TraineeProfileUpdate profile) {

        log.debug("Trainee profile update requested");

        authenticationGuard.requireTrainee(request);

        Objects.requireNonNull(profile, "Trainee profile update cannot be null");

        Trainee existing = traineeDao
                .selectByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Trainee not found"
                ));

        Trainee updated = new Trainee(
                existing.getUserId(),
                profile.firstName(),
                profile.lastName(),
                existing.getUserName(),
                existing.getPassword(),
                existing.isActive(),
                existing.getTraineeId(),
                profile.dateOfBirth(),
                profile.address()
        );

        TraineeValidationService.validateForUpdate(updated);

        userCredentialsService.updateCredentials(existing, updated);

        Trainee result = traineeDao.update(updated);

        result.setPassword(null);

        log.debug("Trainee profile update processed. Trainee ID: {}", result.getTraineeId());

        return result;
    }

    @Override
    public void delete(Long id) {

        log.debug("Trainee deletion requested. ID: {}", id);

        IdValidationService.validateId(id, "Trainee ID");

        traineeDao.delete(id);

        log.debug("Trainee and associated trainings scheduled for deletion. ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> select(AuthenticationRequest request) {
        log.debug("Trainee profile selection requested");

        authenticationGuard.requireTrainee(request);

        return traineeDao.selectByUsername(request.username())
                .map(trainee -> {
                    trainee.setPassword(null);
                    return trainee;
                });
        }

    @Override
    public void activate(AuthenticationRequest request) {
        changeStatus(request, true);
    }

    @Override
    public void deactivate(AuthenticationRequest request) {
        changeStatus(request, false);
    }

    @Override
    public void delete(AuthenticationRequest request) {
        log.debug("Trainee profile deletion requested");

        authenticationGuard.requireTrainee(request);

        Trainee trainee = traineeDao.selectByUsername(request.username()).orElseThrow(() -> new IllegalArgumentException("Trainee not found"));

        traineeDao.delete(trainee.getTraineeId());

        log.debug("Trainee profile deletion processed. Trainee ID: {}", trainee.getTraineeId());
    }

    private void changeStatus(AuthenticationRequest request, boolean active) {
        authenticationGuard.requireTrainee(request);

        userStatusService.changeStatus(request.username(), active);
    }
}