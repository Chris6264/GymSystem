package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.model.Trainer;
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
class TrainerServiceTest {

    private static final String USERNAME = "Jane.Smith";
    private static final String PASSWORD = "DemoPass01";
    private static final String PASSWORD_HASH = "stored-password-hash";

    @Mock
    private TrainerDao dao;

    @Mock
    private UserCredentialsService credentials;

    @Mock
    private AuthenticationGuard authenticationGuard;

    @Mock
    private UserStatusService userStatusService;

    @InjectMocks
    private TrainerService service;

    private Trainer entity;
    private AuthenticationRequest request;

    @BeforeEach
    void setUp() {

        entity = TestData.trainer();

        request = new AuthenticationRequest(
                USERNAME,
                PASSWORD
        );
    }

    // Creation

    @Test
    void createReturnsDaoResult() {

        Trainer newEntity = newTrainer();

        entity.setPassword(PASSWORD_HASH);

        when(credentials.generateCredentials(newEntity))
                .thenReturn(PASSWORD);

        when(dao.create(newEntity))
                .thenReturn(entity);

        ProfileCreationResult<Trainer> result =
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

        Trainer newEntity = newTrainer();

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
    void createRejectsAssignedTrainerId() {

        Trainer newEntity = newTrainer();

        newEntity.setTrainerId(1L);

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

        Trainer newEntity = newTrainer();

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

        Trainer newEntity = newTrainer();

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

        Trainer result = service.select(request)
                .orElseThrow();

        assertSame(entity, result);
        assertNull(result.getPassword());

        InOrder order = inOrder(
                authenticationGuard,
                dao
        );

        order.verify(authenticationGuard)
                .requireTrainer(request);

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
                .requireTrainer(request);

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
                .requireTrainer(request);

        AuthenticationException exception = assertThrows(
                AuthenticationException.class,
                () -> service.select(request)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainer(request);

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
                .requireTrainer(null);

        assertThrows(
                AuthenticationException.class,
                () -> service.select(null)
        );

        verify(authenticationGuard)
                .requireTrainer(null);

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

        TrainerProfileUpdate profile =
                new TrainerProfileUpdate(
                        "Daniel",
                        entity.getLastName(),
                        2L
                );

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        when(dao.update(any(Trainer.class)))
                .thenAnswer(invocation -> {

                    Trainer updated = invocation.getArgument(0);

                    assertNotSame(entity, updated);

                    assertEquals(
                            entity.getUserId(),
                            updated.getUserId()
                    );

                    assertEquals(
                            entity.getTrainerId(),
                            updated.getTrainerId()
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

                    assertEquals(profile.specializationId(), updated.getSpecialization().getTrainingTypeId());

                    return updated;
                });

        Trainer result = service.update(request, profile);

        ArgumentCaptor<Trainer> captor =
                ArgumentCaptor.forClass(Trainer.class);

        InOrder order = inOrder(
                authenticationGuard,
                dao,
                credentials
        );

        order.verify(authenticationGuard)
                .requireTrainer(request);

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

        TrainerProfileUpdate profile = validProfileUpdate();

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainer(request);

        verify(dao).selectByUsername(USERNAME);

        verify(dao, never()).update(any());

        verifyNoInteractions(
                credentials,
                userStatusService
        );
    }

    @Test
    void updateRejectsInvalidData() {

        TrainerProfileUpdate profile =
                new TrainerProfileUpdate(
                        "",
                        entity.getLastName(),
                        1L
                );

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainer(request);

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
                .requireTrainer(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void updateRejectsInvalidCredentials() {

        TrainerProfileUpdate profile = validProfileUpdate();

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainer(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.update(request, profile)
        );

        verify(authenticationGuard)
                .requireTrainer(request);

        verifyNoInteractions(
                dao,
                credentials,
                userStatusService
        );
    }

    @Test
    void updatePropagatesDaoException() {

        TrainerProfileUpdate profile = validProfileUpdate();

        IllegalStateException failure =
                new IllegalStateException("Update failed");

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        when(dao.update(any(Trainer.class)))
                .thenThrow(failure);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.update(request, profile)
        );

        assertSame(failure, exception);

        verify(authenticationGuard)
                .requireTrainer(request);

        verify(dao).selectByUsername(USERNAME);

        verify(credentials)
                .preserveCredentials(
                        same(entity),
                        any(Trainer.class)
                );

        verify(dao).update(any(Trainer.class));

        verifyNoInteractions(userStatusService);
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
                .requireTrainer(request);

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
                .requireTrainer(request);

        order.verify(userStatusService)
                .changeStatus(USERNAME, false);

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void activateRejectsInvalidCredentials() {

        doThrow(new AuthenticationException("Invalid credentials"))
                .when(authenticationGuard)
                .requireTrainer(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.activate(request)
        );

        verify(authenticationGuard)
                .requireTrainer(request);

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
                .requireTrainer(request);

        assertThrows(
                AuthenticationException.class,
                () -> service.deactivate(request)
        );

        verify(authenticationGuard)
                .requireTrainer(request);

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
                .requireTrainer(request);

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
                .requireTrainer(request);

        verify(userStatusService)
                .changeStatus(USERNAME, false);

        verifyNoInteractions(dao, credentials);
    }

    // Test data helpers

    private Trainer newTrainer() {

        Trainer trainer = TestData.trainer();

        trainer.setTrainerId(null);
        trainer.setUserId(null);

        return trainer;
    }

    private TrainerProfileUpdate validProfileUpdate() {

        return new TrainerProfileUpdate(
                entity.getFirstName(),
                entity.getLastName(),
                1L
        );
    }

    @Test
    void updateRejectsInvalidSpecialization() {
        var profile = new TrainerProfileUpdate("Jane", "Smith", 0L);
        when(dao.selectByUsername(USERNAME)).thenReturn(Optional.of(entity));
        assertThrows(IllegalArgumentException.class, () -> service.update(request, profile));
        verify(dao, never()).update(any());
        verifyNoInteractions(credentials);
    }

}
