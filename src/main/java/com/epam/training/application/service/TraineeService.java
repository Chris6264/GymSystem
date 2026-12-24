package com.epam.training.application.service;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.out.RegistrationMetrics;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.service.TraineeValidationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@Transactional
public class TraineeService implements TraineeUseCase {

    private TraineeDao traineeDao;
    private UserCredentialsService userCredentialsService;
    private AuthenticationGuard authenticationGuard;
    private UserStatusService userStatusService;
    private TrainerDao trainerDao;
    private RegistrationMetrics registrationMetrics;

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

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setRegistrationMetrics(RegistrationMetrics registrationMetrics) {
        this.registrationMetrics = registrationMetrics;
    }

    @Override
    public ProfileCreationResult<Trainee> create(Trainee trainee) {
        log.debug("Trainee creation requested");

        TraineeValidationService.validateForCreation(trainee);

        String initialPassword = userCredentialsService.generateCredentials(trainee);
        Trainee createdTrainee = traineeDao.create(trainee);

        createdTrainee.setPassword(null);

        registrationMetrics.recordTraineeRegistration();

        log.debug("Trainee created. Trainee ID: {}", createdTrainee.getTraineeId());

        return new ProfileCreationResult<>(createdTrainee, initialPassword);
    }

    @Override
    public TraineeProfile update(AuthenticatedUser user, String username, TraineeProfileUpdate profile) {
        log.debug("Trainee profile update requested");

        authenticationGuard.requireTrainee(user, username);

        if (profile == null) throw new ValidationException("Trainee profile update cannot be null");
        if (profile.active() == null) throw new ValidationException("Active status cannot be null");

        Trainee existing = traineeDao.selectByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));

        Trainee updated = new Trainee(existing.getUserId(), profile.firstName(), profile.lastName(),
                existing.getUserName(), existing.getPassword(), profile.active(),
                existing.getTraineeId(), profile.dateOfBirth(), profile.address());

        TraineeValidationService.validateForUpdate(updated);

        Trainee result = traineeDao.update(updated);

        log.debug("Trainee profile update processed. Trainee ID: {}", result.getTraineeId());

        return toProfile(result);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TraineeProfile> select(AuthenticatedUser user, String username) {
        authenticationGuard.requireTrainee(user, username);

        return traineeDao.selectByUsername(username).map(this::toProfile);
    }

    @Override
    public void activate(AuthenticatedUser user, String username) {
        changeStatus(user, username, true);
    }

    @Override
    public void deactivate(AuthenticatedUser user, String username) {
        changeStatus(user, username, false);
    }

    @Override
    public void delete(AuthenticatedUser user, String username) {
        log.debug("Trainee profile deletion requested");

        authenticationGuard.requireTrainee(user, username);

        Trainee trainee = traineeDao.selectByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));

        traineeDao.delete(trainee.getTraineeId());

        log.debug("Trainee profile deletion processed. Trainee ID: {}", trainee.getTraineeId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedTrainers(AuthenticatedUser user, String username) {
        log.debug("Active unassigned trainers search requested");

        authenticationGuard.requireTrainee(user, username);

        List<Trainer> trainers = trainerDao.findActiveUnassignedByTraineeUsername(username);
        trainers.forEach(trainer -> trainer.setPassword(null));

        log.debug("Active unassigned trainers search processed. Results: {}", trainers.size());

        return trainers;
    }

    @Override
    public List<Trainer> updateTrainers(AuthenticatedUser user, String username, TrainerAssignmentRequest assignment) {
        log.debug("Trainer assignment update requested");

        authenticationGuard.requireTrainee(user, username);

        if (assignment == null) throw new ValidationException("Trainer assignment request cannot be null");

        validateTrainerUsernames(assignment.trainerUsernames());

        List<Trainer> trainers = traineeDao.updateTrainers(username, assignment.trainerUsernames());
        trainers.forEach(trainer -> trainer.setPassword(null));

        log.debug("Trainer assignment update processed. Trainers: {}", trainers.size());

        return trainers;
    }

    private void changeStatus(AuthenticatedUser user, String username, boolean active) {
        if (active) authenticationGuard.requireTraineeForReactivation(user, username);
        else authenticationGuard.requireTrainee(user, username);

        userStatusService.changeStatus(username, active);
    }

    private void validateTrainerUsernames(Set<String> usernames) {
        for (String username : usernames) {
            if (username == null || username.isBlank()) throw new ValidationException("Trainer username cannot be null or blank");
        }
    }

    private TraineeProfile toProfile(Trainee trainee) {
        return new TraineeProfile(trainee.getUserName(), trainee.getFirstName(), trainee.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), trainee.isActive(),
                trainerDao.findAssignedByTraineeUsername(trainee.getUserName()));
    }
}