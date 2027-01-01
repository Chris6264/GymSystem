package com.epam.training.application.service;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.RegistrationResult;
import com.epam.training.application.port.in.RegistrationUseCase;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.AccessTokenIssuer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.User;
import com.epam.training.domain.model.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RegistrationService implements RegistrationUseCase {

    private final TraineeUseCase traineeUseCase;
    private final TrainerUseCase trainerUseCase;
    private final AccessTokenIssuer accessTokenIssuer;

    @Override
    public RegistrationResult registerTrainee(Trainee trainee) {
        ProfileCreationResult<Trainee> result = traineeUseCase.create(trainee);

        return completeRegistration(result, UserRole.TRAINEE);
    }

    @Override
    public RegistrationResult registerTrainer(Trainer trainer) {
        ProfileCreationResult<Trainer> result = trainerUseCase.create(trainer);

        return completeRegistration(result, UserRole.TRAINER);
    }

    private RegistrationResult completeRegistration(ProfileCreationResult<? extends User> result, UserRole role) {
        User profile = result.profile();

        if (profile.getUserId() == null || !profile.isActive()) throw new IllegalStateException("Registration requires a persisted active user");

        AuthenticatedUser user = new AuthenticatedUser(profile.getUserId(), profile.getUserName(), role, profile.isActive(), 0L);

        AccessToken accessToken = accessTokenIssuer.issue(user);

        log.debug("Registration completed. User ID: {}, role: {}", user.userId(), user.role());

        return new RegistrationResult(user.username(), result.initialPassword(), accessToken);
    }
}