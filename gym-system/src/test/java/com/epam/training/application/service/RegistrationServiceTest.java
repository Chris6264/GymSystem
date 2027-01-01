package com.epam.training.application.service;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.in.TrainerUseCase;
import com.epam.training.application.port.out.AccessTokenIssuer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock TraineeUseCase traineeUseCase;
    @Mock TrainerUseCase trainerUseCase;
    @Mock AccessTokenIssuer accessTokenIssuer;

    @InjectMocks RegistrationService service;

    private final AccessToken token = new AccessToken("test-access-token", 900);

    @Test
    void traineeRegistrationReturnsCredentialsAndAccessToken() {
        Trainee trainee = mock(Trainee.class);
        Trainee created = mock(Trainee.class);

        var user = new AuthenticatedUser(1L, "John.Smith", UserRole.TRAINEE, true);

        when(created.getUserId()).thenReturn(1L);
        when(created.getUserName()).thenReturn("John.Smith");
        when(created.isActive()).thenReturn(true);

        when(traineeUseCase.create(trainee)).thenReturn(new ProfileCreationResult<>(created, "TestPass12"));
        when(accessTokenIssuer.issue(user)).thenReturn(token);

        var result = service.registerTrainee(trainee);

        assertEquals("John.Smith", result.username());
        assertEquals("TestPass12", result.initialPassword());
        assertSame(token, result.accessToken());

        var order = inOrder(traineeUseCase, accessTokenIssuer);

        order.verify(traineeUseCase).create(trainee);
        order.verify(accessTokenIssuer).issue(user);

        verifyNoInteractions(trainerUseCase);
    }

    @Test
    void trainerRegistrationReturnsCredentialsAndAccessToken() {
        Trainer trainer = mock(Trainer.class);
        Trainer created = mock(Trainer.class);

        var user = new AuthenticatedUser(2L, "Jane.Smith", UserRole.TRAINER, true);

        when(created.getUserId()).thenReturn(2L);
        when(created.getUserName()).thenReturn("Jane.Smith");
        when(created.isActive()).thenReturn(true);

        when(trainerUseCase.create(trainer)).thenReturn(new ProfileCreationResult<>(created, "TestPass12"));
        when(accessTokenIssuer.issue(user)).thenReturn(token);

        var result = service.registerTrainer(trainer);

        assertEquals("Jane.Smith", result.username());
        assertEquals("TestPass12", result.initialPassword());
        assertSame(token, result.accessToken());

        var order = inOrder(trainerUseCase, accessTokenIssuer);

        order.verify(trainerUseCase).create(trainer);
        order.verify(accessTokenIssuer).issue(user);

        verifyNoInteractions(traineeUseCase);
    }

    @Test
    void failedRegistrationDoesNotIssueAccessToken() {
        Trainee trainee = mock(Trainee.class);

        when(traineeUseCase.create(trainee)).thenThrow(new IllegalStateException("Registration failed"));

        assertThrows(IllegalStateException.class, () -> service.registerTrainee(trainee));

        verifyNoInteractions(accessTokenIssuer);
    }

    @Test
    void inactiveProfileCannotReceiveAccessToken() {
        Trainee trainee = mock(Trainee.class);
        Trainee created = mock(Trainee.class);

        when(created.getUserId()).thenReturn(1L);
        when(created.isActive()).thenReturn(false);

        when(traineeUseCase.create(trainee)).thenReturn(new ProfileCreationResult<>(created, "TestPass12"));

        assertThrows(IllegalStateException.class, () -> service.registerTrainee(trainee));

        verifyNoInteractions(accessTokenIssuer);
    }

    @Test
    void profileWithoutUserIdCannotReceiveAccessToken() {
        Trainer trainer = mock(Trainer.class);
        Trainer created = mock(Trainer.class);

        when(created.getUserId()).thenReturn(null);

        when(trainerUseCase.create(trainer)).thenReturn(new ProfileCreationResult<>(created, "TestPass12"));

        assertThrows(IllegalStateException.class, () -> service.registerTrainer(trainer));

        verifyNoInteractions(accessTokenIssuer);
    }
}