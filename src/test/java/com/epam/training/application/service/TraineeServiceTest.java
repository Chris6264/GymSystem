package com.epam.training.application.service;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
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
    private TrainingDao trainingDao;

    @Mock
    private UserCredentialsService credentials;

    @InjectMocks
    private TraineeService service;

    private Trainee entity;

    @BeforeEach
    void setUp() {
        entity = TestData.trainee();
    }

    @Test
    void createReturnsDaoResult() {
        when(dao.create(entity)).thenReturn(entity);

        assertSame(entity, service.create(entity));

        verify(credentials).generateCredentials(entity);
        verify(dao).create(entity);
        verifyNoInteractions(trainingDao);
    }

    @Test
    void createRejectsInvalidData() {
        entity.setFirstName("");

        assertThrows(IllegalArgumentException.class,
                () -> service.create(entity));

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void createPropagatesDuplicate() {
        when(dao.create(entity))
                .thenThrow(new IllegalArgumentException("Duplicate"));

        assertThrows(IllegalArgumentException.class,
                () -> service.create(entity));

        verify(credentials).generateCredentials(entity);
        verify(dao).create(entity);
        verifyNoInteractions(trainingDao);
    }

    @Test
    void selectReturnsPresent() {
        when(dao.select(1L)).thenReturn(Optional.of(entity));

        assertSame(entity, service.select(1L).orElseThrow());

        verify(dao).select(1L);
        verifyNoInteractions(credentials, trainingDao);
    }

    @Test
    void selectReturnsEmpty() {
        when(dao.select(999L)).thenReturn(Optional.empty());

        assertTrue(service.select(999L).isEmpty());

        verify(dao).select(999L);
        verifyNoInteractions(credentials, trainingDao);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void selectRejectsInvalidId(Long id) {
        assertThrows(IllegalArgumentException.class,
                () -> service.select(id));

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void updatePreservesOriginalUserId() {
        Trainee existing = TestData.trainee();
        entity.setUserId(99L);

        when(dao.select(1L)).thenReturn(Optional.of(existing));
        when(dao.update(entity)).thenReturn(entity);

        assertSame(entity, service.update(entity));
        assertEquals(existing.getUserId(), entity.getUserId());

        InOrder order = inOrder(dao, credentials);

        order.verify(dao).select(1L);
        order.verify(credentials).updateCredentials(existing, entity);
        order.verify(dao).update(entity);

        verifyNoInteractions(trainingDao);
    }

    @Test
    void updateRejectsMissing() {
        when(dao.select(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.update(entity));

        verify(dao).select(1L);
        verify(dao, never()).update(any());
        verifyNoInteractions(credentials, trainingDao);
    }

    @Test
    void updateRejectsInvalidData() {
        entity.setFirstName("");

        assertThrows(IllegalArgumentException.class,
                () -> service.update(entity));

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void deleteRemovesAssociatedTrainingsBeforeTrainee() {
        when(dao.select(1L)).thenReturn(Optional.of(entity));

        service.delete(1L);

        InOrder order = inOrder(dao, trainingDao);

        order.verify(dao).select(1L);
        order.verify(trainingDao).deleteByTraineeId(1L);
        order.verify(dao).delete(1L);

        verifyNoInteractions(credentials);
    }

    @Test
    void deleteRejectsMissingTrainee() {
        when(dao.select(999L)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.delete(999L)
        );

        assertEquals("Trainee not found", exception.getMessage());

        verify(dao).select(999L);
        verify(dao, never()).delete(any());
        verifyNoInteractions(trainingDao, credentials);
    }

    @Test
    void deleteDoesNotRemoveTraineeWhenTrainingDeletionFails() {
        when(dao.select(1L)).thenReturn(Optional.of(entity));

        IllegalStateException failure =
                new IllegalStateException("Training deletion failed");

        doThrow(failure)
                .when(trainingDao).deleteByTraineeId(1L);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.delete(1L)
        );

        assertSame(failure, exception);

        verify(dao).select(1L);
        verify(trainingDao).deleteByTraineeId(1L);
        verify(dao, never()).delete(any());
        verifyNoInteractions(credentials);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void deleteRejectsInvalidId(Long id) {
        assertThrows(IllegalArgumentException.class,
                () -> service.delete(id));

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void selectRejectsNullId() {
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.select(null)
        );

        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void deleteRejectsNullId() {
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.delete(null)
        );

        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void createRejectsNullEntity() {
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.create(null)
        );

        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);

        verifyNoInteractions(dao, credentials, trainingDao);
    }

    @Test
    void updateRejectsNullEntity() {
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.update(null)
        );

        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);

        verifyNoInteractions(dao, credentials, trainingDao);
    }
}