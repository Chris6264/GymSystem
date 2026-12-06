package com.epam.training.application.service;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock
    private TraineeDao dao;

    @Mock
    private UserCredentialsService credentials;

    @InjectMocks
    private TraineeService service;

    private Trainee entity;

    @BeforeEach
    void setUp() {
        entity = TestData.trainee();
    }

    // Creation

    @Test
    void createReturnsDaoResult() {

        Trainee newEntity = newTrainee();

        when(dao.create(newEntity)).thenReturn(entity);

        assertSame(entity, service.create(newEntity));

        InOrder order = inOrder(credentials, dao);

        order.verify(credentials).generateCredentials(newEntity);
        order.verify(dao).create(newEntity);
    }

    @Test
    void createRejectsInvalidData() {

        Trainee newEntity = newTrainee();
        newEntity.setFirstName("");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void createRejectsAssignedTraineeId() {

        Trainee newEntity = newTrainee();
        newEntity.setTraineeId(1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void createRejectsAssignedUserId() {

        Trainee newEntity = newTrainee();
        newEntity.setUserId(1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(newEntity)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void createPropagatesDaoException() {

        Trainee newEntity = newTrainee();

        IllegalStateException failure =
                new IllegalStateException("Persistence failed");

        when(dao.create(newEntity)).thenThrow(failure);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.create(newEntity)
        );

        assertSame(failure, exception);

        verify(credentials).generateCredentials(newEntity);
        verify(dao).create(newEntity);
    }

    @Test
    void createRejectsNullEntity() {

        assertThrows(
                NullPointerException.class,
                () -> service.create(null)
        );

        verifyNoInteractions(dao, credentials);
    }

    // Selection

    @Test
    void selectReturnsPresent() {

        when(dao.select(1L)).thenReturn(Optional.of(entity));

        assertSame(
                entity,
                service.select(1L).orElseThrow()
        );

        verify(dao).select(1L);
        verifyNoInteractions(credentials);
    }

    @Test
    void selectReturnsEmpty() {

        when(dao.select(999L)).thenReturn(Optional.empty());

        assertTrue(service.select(999L).isEmpty());

        verify(dao).select(999L);
        verifyNoInteractions(credentials);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void selectRejectsInvalidId(Long id) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.select(id)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void selectRejectsNullId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.select(null)
        );

        verifyNoInteractions(dao, credentials);
    }

    // Update

    @Test
    void updatePreservesOriginalUserId() {

        Trainee existing = TestData.trainee();

        entity.setUserId(99L);

        when(dao.select(1L)).thenReturn(Optional.of(existing));
        when(dao.update(entity)).thenReturn(entity);

        assertSame(entity, service.update(entity));

        assertEquals(
                existing.getUserId(),
                entity.getUserId()
        );

        InOrder order = inOrder(dao, credentials);

        order.verify(dao).select(1L);
        order.verify(credentials).updateCredentials(existing, entity);
        order.verify(dao).update(entity);
    }

    @Test
    void updateRejectsMissing() {

        when(dao.select(1L)).thenReturn(Optional.empty());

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
    void updateRejectsNullTraineeId() {

        entity.setTraineeId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.update(entity)
        );

        verifyNoInteractions(dao, credentials);
    }

    // Deletion

    @Test
    void deleteDelegatesToDao() {

        service.delete(1L);

        verify(dao).delete(1L);
        verify(dao, never()).select(any());

        verifyNoInteractions(credentials);
    }

    @Test
    void deleteRejectsMissingTrainee() {

        doThrow(new IllegalArgumentException("Trainee not found"))
                .when(dao).delete(999L);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.delete(999L)
        );

        assertEquals(
                "Trainee not found",
                exception.getMessage()
        );

        verify(dao).delete(999L);
        verifyNoInteractions(credentials);
    }

    @Test
    void deletePropagatesDaoException() {

        IllegalStateException failure =
                new IllegalStateException("Deletion failed");

        doThrow(failure).when(dao).delete(1L);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.delete(1L)
        );

        assertSame(failure, exception);

        verify(dao).delete(1L);
        verifyNoInteractions(credentials);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void deleteRejectsInvalidId(Long id) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.delete(id)
        );

        verifyNoInteractions(dao, credentials);
    }

    @Test
    void deleteRejectsNullId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.delete(null)
        );

        verifyNoInteractions(dao, credentials);
    }

    // Test data helper

    private Trainee newTrainee() {

        Trainee trainee = TestData.trainee();

        trainee.setTraineeId(null);
        trainee.setUserId(null);

        return trainee;
    }
}