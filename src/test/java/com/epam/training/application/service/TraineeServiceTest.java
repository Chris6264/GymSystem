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

    @Test
    void createReturnsDaoResult() {
        when(dao.create(entity)).thenReturn(entity);
        assertSame(entity, service.create(entity));
        verify(credentials).generateCredentials(entity);
        verify(dao).create(entity);
    }

    @Test
    void createRejectsInvalidData() {
        entity.setFirstName("");
        assertThrows(IllegalArgumentException.class, () -> service.create(entity));
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void createPropagatesDuplicate() {
        when(dao.create(entity)).thenThrow(new IllegalArgumentException("Duplicate"));
        assertThrows(IllegalArgumentException.class, () -> service.create(entity));
        verify(credentials).generateCredentials(entity);
        verify(dao).create(entity);
    }

    @Test
    void selectReturnsPresent() {
        when(dao.select(1L)).thenReturn(Optional.of(entity));
        assertSame(entity, service.select(1L).orElseThrow());
        verify(dao).select(1L);
    }

    @Test
    void selectReturnsEmpty() {
        when(dao.select(999L)).thenReturn(Optional.empty());
        assertTrue(service.select(999L).isEmpty());
        verify(dao).select(999L);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void selectRejectsInvalidId(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.select(id));
        verifyNoInteractions(dao, credentials);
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
    }

    @Test
    void updateRejectsMissing() {
        when(dao.select(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.update(entity));
        verify(dao).select(1L);
        verify(dao, never()).update(any());
        verifyNoInteractions(credentials);
    }

    @Test
    void updateRejectsInvalidData() {
        entity.setFirstName("");
        assertThrows(IllegalArgumentException.class, () -> service.update(entity));
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void deleteDelegates() {
        service.delete(1L);
        verify(dao).delete(1L);
    }

    @Test
    void deletePropagatesMissing() {
        doThrow(new IllegalArgumentException("Trainee not found")).when(dao).delete(999L);
        assertThrows(IllegalArgumentException.class, () -> service.delete(999L));
        verify(dao).delete(999L);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    void deleteRejectsInvalidId(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.delete(id));
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void selectRejectsNullId() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.select(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void deleteRejectsNullId() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.delete(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void createRejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.create(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao, credentials);
    }

    @Test
    void updateRejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.update(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao, credentials);
    }
}
