package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.dto.TraineeSummary;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.RegistrationMetrics;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock TrainerDao dao;
    @Mock TraineeDao traineeDao;
    @Mock UserCredentialsService credentials;
    @Mock AuthenticationGuard authenticationGuard;
    @Mock UserStatusService userStatusService;
    @Mock RegistrationMetrics registrationMetrics;
    @InjectMocks TrainerService service;

    private final String username = "Jane.Smith";
    private final AuthenticationRequest request = new AuthenticationRequest(username, "TestPass123");
    private Trainer entity;

    @BeforeEach
    void setUp() {
        entity = TestData.trainer();
    }

    private Trainer newEntity() {
        Trainer value = TestData.trainer();
        value.setUserId(null);
        value.setTrainerId(null);
        return value;
    }

    private TrainerProfileUpdate update() {
        return new TrainerProfileUpdate("Changed", "Name", false);
    }

    @Test
    void createGeneratesCredentialsAndReturnsRedactedProfile() {
        var input = newEntity();

        when(credentials.generateCredentials(input)).thenReturn("TestPass123");
        when(dao.create(input)).thenReturn(entity);

        ProfileCreationResult<Trainer> result = service.create(input);

        assertSame(entity, result.profile());
        assertEquals("TestPass123", result.initialPassword());
        assertNull(result.profile().getPassword());

        var order = inOrder(credentials, dao, registrationMetrics);
        order.verify(credentials).generateCredentials(input);
        order.verify(dao).create(input);
        order.verify(registrationMetrics).recordTrainerRegistration();
        verifyNoMoreInteractions(registrationMetrics);

        verifyNoInteractions(authenticationGuard, userStatusService);
    }

    @Test
    void createRejectsInvalidName() {
        var input = newEntity();
        input.setFirstName(" ");

        assertThrows(ValidationException.class, () -> service.create(input));
        verifyNoInteractions(dao, credentials, registrationMetrics);
    }

    @Test
    void createRejectsGeneratedProfileId() {
        var input = newEntity();
        input.setTrainerId(9L);

        assertThrows(ValidationException.class, () -> service.create(input));
        verifyNoInteractions(dao, credentials, registrationMetrics);
    }

    @Test
    void createRejectsGeneratedUserId() {
        var input = newEntity();
        input.setUserId(9L);

        assertThrows(ValidationException.class, () -> service.create(input));
        verifyNoInteractions(dao, credentials, registrationMetrics);
    }

    @Test
    void createRejectsNull() {
        assertThrows(ValidationException.class, () -> service.create(null));
        verifyNoInteractions(dao, credentials, registrationMetrics);
    }

    @Test
    void createPropagatesPersistenceFailure() {
        var input = newEntity();

        when(dao.create(input)).thenThrow(new IllegalStateException("DB failure"));

        assertThrows(IllegalStateException.class, () -> service.create(input));
        verifyNoInteractions(registrationMetrics);
    }

    @Test
    void createPropagatesCredentialGenerationFailure() {
        var input = newEntity();

        when(credentials.generateCredentials(input)).thenThrow(new IllegalStateException("Credential generation failed"));

        assertThrows(IllegalStateException.class, () -> service.create(input));
        verifyNoInteractions(dao, registrationMetrics);
    }

    @Test
    void selectMapsProfileAndAssignedUsers() {
        Trainee trainee = TestData.trainee();

        TraineeSummary summary = new TraineeSummary(
                trainee.getUserName(),
                trainee.getFirstName(),
                trainee.getLastName()
        );

        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));
        when(traineeDao.findAssignedByTrainerUsername(username)).thenReturn(List.of(summary));

        var profile = service.select(request, username).orElseThrow();

        assertEquals(username, profile.username());
        assertEquals(entity.getFirstName(), profile.firstName());
        assertEquals(entity.getLastName(), profile.lastName());
        assertEquals(entity.isActive(), profile.active());
        assertEquals(entity.getSpecialization(), profile.specialization());

        assertEquals(1, profile.trainees().size());
        assertEquals(summary.username(), profile.trainees().getFirst().username());
        assertEquals(summary.firstName(), profile.trainees().getFirst().firstName());
        assertEquals(summary.lastName(), profile.trainees().getFirst().lastName());

        verify(authenticationGuard).requireTrainer(request, username);
        verify(dao).selectByUsername(username);
        verify(traineeDao).findAssignedByTrainerUsername(username);
    }

    @Test
    void selectMissingReturnsEmpty() {
        when(dao.selectByUsername(username)).thenReturn(Optional.empty());

        assertTrue(service.select(request, username).isEmpty());

        verifyNoInteractions(traineeDao);
    }

    @Test
    void selectRejectsUnauthorizedOwnerBeforeDao() {
        doThrow(new AuthorizationException("Forbidden"))
                .when(authenticationGuard).requireTrainer(request, "Other.User");

        assertThrows(AuthorizationException.class, () -> service.select(request, "Other.User"));

        verifyNoInteractions(dao, traineeDao);
    }

    @Test
    void updatePreservesIdentityAndPasswordAndMapsChangedFields() {
        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));

        String originalPassword = entity.getPassword();

        when(dao.update(any(Trainer.class))).thenAnswer(invocation -> {
            Trainer saved = invocation.getArgument(0);
            assertEquals(originalPassword, saved.getPassword());
            return saved;
        });

        var profile = service.update(request, username, update());

        var captor = ArgumentCaptor.forClass(Trainer.class);
        verify(dao).update(captor.capture());

        Trainer saved = captor.getValue();

        assertEquals(entity.getUserId(), saved.getUserId());
        assertEquals(entity.getTrainerId(), saved.getTrainerId());
        assertEquals(username, saved.getUserName());
        assertEquals("Changed", saved.getFirstName());
        assertEquals("Name", saved.getLastName());
        assertFalse(saved.isActive());

        assertEquals(entity.getSpecialization().getTrainingTypeId(),
                saved.getSpecialization().getTrainingTypeId());

        assertEquals(username, profile.username());
        assertEquals("Changed", profile.firstName());
        assertEquals("Name", profile.lastName());
        assertFalse(profile.active());

        verifyNoInteractions(credentials);
    }

    @Test
    void updateRejectsMissingProfile() {
        when(dao.selectByUsername(username)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.update(request, username, update()));

        verify(dao, never()).update(any());
    }

    @Test
    void updateRejectsNullBody() {
        assertThrows(ValidationException.class, () -> service.update(request, username, null));

        verify(dao, never()).update(any());
    }

    @Test
    void updateRejectsNullActive() {
        var invalidUpdate = new TrainerProfileUpdate("Changed", "Name", null);

        assertThrows(ValidationException.class, () -> service.update(request, username, invalidUpdate));

        verify(dao, never()).update(any());
    }

    @Test
    void updateRejectsInvalidName() {
        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));

        var invalidUpdate = new TrainerProfileUpdate(" ", "Name", true);

        assertThrows(ValidationException.class, () -> service.update(request, username, invalidUpdate));

        verify(dao, never()).update(any());
    }

    @Test
    void updateRejectsInvalidCredentialsBeforePersistence() {
        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard).requireTrainer(request, username);

        assertThrows(AuthenticationException.class, () -> service.update(request, username, update()));

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void updatePropagatesPersistenceFailure() {
        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));
        when(dao.update(any(Trainer.class))).thenThrow(new IllegalStateException("DB failure"));

        assertThrows(IllegalStateException.class, () -> service.update(request, username, update()));
    }

    @Test
    void activationDelegatesToStatusService() {
        service.activate(request, username);

        verify(authenticationGuard).requireTrainerForReactivation(request, username);
        verify(userStatusService).changeStatus(username, true);
    }

    @Test
    void deactivationDelegatesToStatusService() {
        service.deactivate(request, username);

        verify(authenticationGuard).requireTrainer(request, username);
        verify(userStatusService).changeStatus(username, false);
    }

    @Test
    void statusConflictPropagates() {
        doThrow(new ConflictException("Already active"))
                .when(userStatusService).changeStatus(username, true);

        assertThrows(ConflictException.class, () -> service.activate(request, username));
    }

    @Test
    void statusChangeRequiresOwnership() {
        doThrow(new AuthorizationException("Forbidden"))
                .when(authenticationGuard).requireTrainer(request, "Other.User");

        assertThrows(AuthorizationException.class, () -> service.deactivate(request, "Other.User"));

        verifyNoInteractions(userStatusService);
    }
}
