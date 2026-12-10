package com.epam.training.application.service;

import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import java.util.List;
import java.util.Set;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "DemoPass01";
    private static final String PASSWORD_HASH = "stored-password-hash";

    @Mock
    private TraineeDao dao;

    @Mock
    private UserCredentialsService credentials;

    @Mock
    private AuthenticationGuard authenticationGuard;

    @Mock
    private UserStatusService userStatusService;

    @Mock
    private TrainerDao trainerDao;

    @InjectMocks
    private TraineeService service;

    private Trainee entity;
    private AuthenticationRequest request;

    @BeforeEach
    void setUp() {

        entity = TestData.trainee();

        request = new AuthenticationRequest(
                USERNAME,
                PASSWORD
        );
    }

    // Creation

    @Test
    void createReturnsDaoResult() {

        Trainee newEntity = newTrainee();

        entity.setPassword(PASSWORD_HASH);

        when(credentials.generateCredentials(newEntity))
                .thenReturn(PASSWORD);

        when(dao.create(newEntity))
                .thenReturn(entity);

        ProfileCreationResult<Trainee> result =
                service.create(newEntity);

        assertSame(entity, result.profile());
        assertEquals(PASSWORD, result.initialPassword());
        assertNull(result.profile().getPassword());

        InOrder order = inOrder(credentials, dao);

        order.verify(credentials)
                .generateCredentials(newEntity);

        order.verify(dao).create(newEntity);

        verifyNoInteractions(
                authenticationGuard,
                userStatusService
        );
    }

    @Test
    void createRejectsInvalidData() {

        Trainee newEntity = newTrainee();

        newEntity.setFirstName("");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(
                dao,
                credentials,
                authenticationGuard,
                userStatusService
        );
    }

    @Test
    void createRejectsAssignedTraineeId() {

        Trainee newEntity = newTrainee();

        newEntity.setTraineeId(1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(
                dao,
                credentials,
                authenticationGuard,
                userStatusService
        );
    }

    @Test
    void createRejectsAssignedUserId() {

        Trainee newEntity = newTrainee();

        newEntity.setUserId(1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(
                dao,
                credentials,
                authenticationGuard,
                userStatusService
        );
    }

    @Test
    void createPropagatesDaoException() {

        Trainee newEntity = newTrainee();

        IllegalStateException failure =
                new IllegalStateException("Persistence failed");

        when(credentials.generateCredentials(newEntity))
                .thenReturn(PASSWORD);

        when(dao.create(newEntity))
                .thenThrow(failure);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.create(newEntity)
        );

        assertSame(failure, exception);

        verify(credentials).generateCredentials(newEntity);
        verify(dao).create(newEntity);

        verifyNoInteractions(
                authenticationGuard,
                userStatusService
        );
    }

    @Test
    void createRejectsNullEntity() {

        assertThrows(
                NullPointerException.class,
                () -> service.create(null)
        );

        verifyNoInteractions(
                dao,
                credentials,
                authenticationGuard,
                userStatusService
        );
    }

    // Selection

    @Test
    void selectReturnsPresent() {

        entity.setPassword(PASSWORD_HASH);

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        Trainee result = service.select(request)
                .orElseThrow();

        assertSame(entity, result);
        assertNull(result.getPassword());

        InOrder order = inOrder(
                authenticationGuard,
                dao
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void selectReturnsEmpty() {

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.empty());

        assertTrue(service.select(request).isEmpty());

        InOrder order = inOrder(
                authenticationGuard,
                dao
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void selectRejectsInvalidCredentials() {

        AuthenticationException failure =
                new AuthenticationException("Invalid credentials");

        doThrow(failure)
                .when(authenticationGuard)
                .requireTrainee(request);

        AuthenticationException exception = assertThrows(
                AuthenticationException.class,
                () -> service.select(request)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void selectRejectsNullRequest() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(null);

        assertThrows(
                AuthenticationException.class,
                () -> service.select(null)
        );

        verify(authenticationGuard)
                .requireTrainee(null);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    // Update

    @Test
    void updatePreservesProtectedFields() {

        entity.setUserName(USERNAME);
        entity.setPassword(PASSWORD_HASH);
        entity.setActive(true);

        TraineeProfileUpdate profile =
                new TraineeProfileUpdate(
                        "Daniel",
                        entity.getLastName(),
                        entity.getDateOfBirth(),
                        "New address"
                );

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        when(dao.update(any(Trainee.class)))
                .thenAnswer(invocation -> {

                    Trainee updated = invocation.getArgument(0);

                    assertNotSame(entity, updated);

                    assertEquals(
                            entity.getUserId(),
                            updated.getUserId()
                    );

                    assertEquals(
                            entity.getTraineeId(),
                            updated.getTraineeId()
                    );

                    assertEquals(
                            entity.getPassword(),
                            updated.getPassword()
                    );

                    assertEquals(
                            entity.isActive(),
                            updated.isActive()
                    );

                    assertEquals(
                            profile.firstName(),
                            updated.getFirstName()
                    );

                    assertEquals(
                            profile.lastName(),
                            updated.getLastName()
                    );

                    assertEquals(
                            profile.dateOfBirth(),
                            updated.getDateOfBirth()
                    );

                    assertEquals(
                            profile.address(),
                            updated.getAddress()
                    );

                    return updated;
                });

        Trainee result = service.update(request, profile);

        ArgumentCaptor<Trainee> captor =
                ArgumentCaptor.forClass(Trainee.class);

        InOrder order = inOrder(
                authenticationGuard,
                dao,
                credentials
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        order.verify(credentials)
                .preserveCredentials(
                        same(entity),
                        captor.capture()
                );

        order.verify(dao)
                .update(same(captor.getValue()));

        assertSame(captor.getValue(), result);

        assertNull(result.getPassword());

        assertEquals(
                PASSWORD_HASH,
                entity.getPassword()
        );

        verifyNoInteractions(userStatusService);
    }

    @Test
    void updateRejectsMissing() {

        TraineeProfileUpdate profile = validProfileUpdate();

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(dao).selectByUsername(USERNAME);

        verify(dao, never()).update(any());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void updateRejectsInvalidData() {

        TraineeProfileUpdate profile =
                new TraineeProfileUpdate(
                        "",
                        entity.getLastName(),
                        entity.getDateOfBirth(),
                        entity.getAddress()
                );

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(dao).selectByUsername(USERNAME);

        verify(dao, never()).update(any());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void updateRejectsNullProfile() {

        assertThrows(
                NullPointerException.class,
                () -> service.update(request, null)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void updateRejectsInvalidCredentials() {

        TraineeProfileUpdate profile = validProfileUpdate();

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void updatePropagatesDaoException() {

        TraineeProfileUpdate profile = validProfileUpdate();

        IllegalStateException failure =
                new IllegalStateException("Update failed");

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        when(dao.update(any(Trainee.class)))
                .thenThrow(failure);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.update(request, profile)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(dao).selectByUsername(USERNAME);

        verify(credentials)
                .preserveCredentials(
                        same(entity),
                        any(Trainee.class)
                );

        verify(dao).update(any(Trainee.class));

        verifyNoInteractions(userStatusService);
    }

    // Deletion

    @Test
    void deleteDelegatesToDao() {

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        service.delete(request);

        InOrder order = inOrder(
                authenticationGuard,
                dao
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        order.verify(dao)
                .delete(entity.getTraineeId());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void deleteRejectsMissingTrainee() {

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.delete(request)
        );

        assertEquals(
                "Trainee not found",
                exception.getMessage()
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(dao).selectByUsername(USERNAME);

        verify(dao, never()).delete(any());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void deletePropagatesDaoException() {

        IllegalStateException failure =
                new IllegalStateException("Deletion failed");

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        doThrow(failure)
                .when(dao)
                .delete(entity.getTraineeId());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.delete(request)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(dao).selectByUsername(USERNAME);

        verify(dao).delete(entity.getTraineeId());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void deleteRejectsInvalidCredentials() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.delete(request)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void deleteRejectsNullRequest() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(null);

        assertThrows(
                AuthenticationException.class,
                () -> service.delete((AuthenticationRequest) null)
        );

        verify(authenticationGuard).requireTrainee(null);

        verifyNoInteractions(dao, credentials, userStatusService);
    }

    // Activation / Deactivation

    @Test
    void activateDelegatesToUserStatusService() {

        service.activate(request);

        InOrder order = inOrder(
                authenticationGuard,
                userStatusService
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(userStatusService)
                .changeStatus(USERNAME, true);

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void deactivateDelegatesToUserStatusService() {

        service.deactivate(request);

        InOrder order = inOrder(
                authenticationGuard,
                userStatusService
        );

        order.verify(authenticationGuard)
                .requireTrainee(request);

        order.verify(userStatusService)
                .changeStatus(USERNAME, false);

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void activateRejectsInvalidCredentials() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.activate(request)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void deactivateRejectsInvalidCredentials() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainee(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.deactivate(request)
        );

        verify(authenticationGuard)
                .requireTrainee(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void activateRejectsAlreadyActiveProfile() {

        IllegalStateException failure =
                new IllegalStateException(
                        "Profile is already active or unavailable"
                );

        doThrow(failure)
                .when(userStatusService)
                .changeStatus(USERNAME, true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.activate(request)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(userStatusService)
                .changeStatus(USERNAME, true);

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void deactivateRejectsAlreadyInactiveProfile() {

        IllegalStateException failure =
                new IllegalStateException(
                        "Profile is already inactive or unavailable"
                );

        doThrow(failure)
                .when(userStatusService)
                .changeStatus(USERNAME, false);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.deactivate(request)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainee(request);

        verify(userStatusService)
                .changeStatus(USERNAME, false);

        verifyNoInteractions(dao, credentials);
    }

    // Test data helpers

    private Trainee newTrainee() {

        Trainee trainee = TestData.trainee();

        trainee.setTraineeId(null);
        trainee.setUserId(null);

        return trainee;
    }

    private TraineeProfileUpdate validProfileUpdate() {

        return new TraineeProfileUpdate(
                entity.getFirstName(),
                entity.getLastName(),
                entity.getDateOfBirth(),
                entity.getAddress(),
                entity.isActive()
        );
    }

    @Test
    void unassignedTrainersAreAuthenticatedAndRedacted() {
        Trainer trainer = TestData.trainer();
        when(trainerDao.findActiveUnassignedByTraineeUsername(USERNAME)).thenReturn(List.of(trainer));
        assertEquals(List.of(trainer), service.getUnassignedTrainers(request));
        assertNull(trainer.getPassword());
        InOrder order = inOrder(authenticationGuard, trainerDao);
        order.verify(authenticationGuard).requireTrainee(request);
        order.verify(trainerDao).findActiveUnassignedByTraineeUsername(USERNAME);
    }
    @Test
    void unassignedTrainersCanBeEmpty() {
        when(trainerDao.findActiveUnassignedByTraineeUsername(USERNAME)).thenReturn(List.of());
        assertTrue(service.getUnassignedTrainers(request).isEmpty());
    }
    @Test
    void unassignedTrainersRejectInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(request);
        assertThrows(AuthenticationException.class, () -> service.getUnassignedTrainers(request));
        verifyNoInteractions(trainerDao);
    }
    @Test
    void assignmentUpdateDelegatesAndRedacts() {
        Trainer trainer = TestData.trainer();
        var assignment = new TrainerAssignmentRequest(Set.of(trainer.getUserName()));
        when(dao.updateTrainers(USERNAME, assignment.trainerUsernames())).thenReturn(List.of(trainer));
        assertEquals(List.of(trainer), service.updateTrainers(request, assignment));
        assertNull(trainer.getPassword());
        InOrder order = inOrder(authenticationGuard, dao);
        order.verify(authenticationGuard).requireTrainee(request);
        order.verify(dao).updateTrainers(USERNAME, assignment.trainerUsernames());
    }
    @Test
    void assignmentUpdateAllowsEmptySet() {
        when(dao.updateTrainers(USERNAME, Set.of())).thenReturn(List.of());
        assertTrue(service.updateTrainers(request, new TrainerAssignmentRequest(Set.of())).isEmpty());
        verify(dao).updateTrainers(USERNAME, Set.of());
    }
    @Test
    void assignmentUpdateRejectsBlankUsername() {
        assertThrows(IllegalArgumentException.class, () -> service.updateTrainers(request, new TrainerAssignmentRequest(Set.of(" "))));
        verifyNoInteractions(dao);
    }
    @Test
    void assignmentUpdateRejectsNullAssignment() {
        assertThrows(NullPointerException.class, () -> service.updateTrainers(request, null));
        verifyNoInteractions(dao);
    }
    @Test
    void assignmentUpdateRejectsInvalidCredentials() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(request);
        assertThrows(AuthenticationException.class, () -> service.updateTrainers(request, new TrainerAssignmentRequest(Set.of())));
        verifyNoInteractions(dao);
    }
    @Test
    void assignmentUpdatePropagatesPersistenceFailure() {
        var assignment = new TrainerAssignmentRequest(Set.of("Missing.Trainer"));
        when(dao.updateTrainers(USERNAME, assignment.trainerUsernames())).thenThrow(new IllegalArgumentException("Trainer not found"));
        assertThrows(IllegalArgumentException.class, () -> service.updateTrainers(request, assignment));
    }

}
