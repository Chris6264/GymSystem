package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.Trainer;
import com.epam.training.support.TestData;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    private static final String USERNAME = "David.Wilson";
    private static final String PASSWORD = "DemoPass01";

    @Mock
    private TrainerDao dao;

    @Mock
    private UserCredentialsService credentials;

    @Mock
    private AuthenticationGuard authenticationGuard;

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

        entity.setPassword("stored-password-hash");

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

        verifyNoInteractions(authenticationGuard);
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
                dao, credentials, authenticationGuard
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
                dao, credentials, authenticationGuard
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
                dao, credentials, authenticationGuard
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

        verifyNoInteractions(authenticationGuard);
    }

    @Test
    void createRejectsNullEntity() {

        assertThrows(
                NullPointerException.class,
                () -> service.create(null)
        );

        verifyNoInteractions(
                dao, credentials, authenticationGuard
        );
    }

    // Selection

    @Test
    void selectReturnsPresent() {

        entity.setPassword("stored-password-hash");

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.of(entity));

        Trainer result = service.select(request)
                .orElseThrow();

        assertSame(entity, result);
        assertNull(result.getPassword());

        InOrder order = inOrder(
                authenticationGuard, dao
        );

        order.verify(authenticationGuard)
                .requireTrainer(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        verifyNoInteractions(credentials);
    }

    @Test
    void selectReturnsEmpty() {

        when(dao.selectByUsername(USERNAME))
                .thenReturn(Optional.empty());

        assertTrue(service.select(request).isEmpty());

        InOrder order = inOrder(
                authenticationGuard, dao
        );

        order.verify(authenticationGuard)
                .requireTrainer(request);

        order.verify(dao)
                .selectByUsername(USERNAME);

        verifyNoInteractions(credentials);
    }

    @Test
    void selectRejectsInvalidCredentials() {

        AuthenticationException failure =
                new AuthenticationException(
                        "Invalid credentials"
                );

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

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void selectRejectsNullRequest() {

        doThrow(new AuthenticationException(
                "Invalid credentials"
        )).when(authenticationGuard)
                .requireTrainer(null);

        assertThrows(
                AuthenticationException.class,
                () -> service.select(null)
        );

        verify(authenticationGuard)
                .requireTrainer(null);

        verifyNoInteractions(dao, credentials);
    }

    // Update

    @Test
    void updatePreservesOriginalUserId() {

        Trainer existing = TestData.trainer();

        entity.setUserId(99L);

        when(dao.select(1L))
                .thenReturn(Optional.of(existing));

        when(dao.update(entity))
                .thenReturn(entity);

        assertSame(entity, service.update(entity));

        assertEquals(
                existing.getUserId(),
                entity.getUserId()
        );

        InOrder order = inOrder(dao, credentials);

        order.verify(dao).select(1L);

        order.verify(credentials)
                .updateCredentials(existing, entity);

        order.verify(dao).update(entity);
    }

    @Test
    void updateRejectsMissing() {

        when(dao.select(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(entity)
        );

        verify(dao).select(1L);
        verify(dao, never()).update(any());

        verifyNoInteractions(credentials);
    }

    @Test
    void updateRejectsInvalidData() {

        entity.setFirstName("");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(entity)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void updateRejectsNullEntity() {

        assertThrows(
                NullPointerException.class,
                () -> service.update(null)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void updateRejectsNullTrainerId() {

        entity.setTrainerId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(entity)
        );

        verifyNoInteractions(dao, credentials);
    }

    // Test data helper

    private Trainer newTrainer() {

        Trainer trainer = TestData.trainer();

        trainer.setTrainerId(null);
        trainer.setUserId(null);

        return trainer;
    }
}