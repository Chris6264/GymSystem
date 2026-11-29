package com.epam.training.application.service;

import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {
    @Mock
    private TrainingDao dao;

    @InjectMocks
    private TrainingService service;

    private Training entity;

    @BeforeEach
    void setUp() {
        entity = TestData.training();
    }

    @Test
    void createReturnsDaoResult() {
        when(dao.create(entity)).thenReturn(entity);
        assertSame(entity, service.create(entity));
        verify(dao).create(entity);
    }

    @Test
    void createRejectsInvalidData() {
        entity.setTrainingName("");
        assertThrows(IllegalArgumentException.class, () -> service.create(entity));
        verifyNoInteractions(dao);
    }

    @Test
    void createPropagatesDuplicate() {
        when(dao.create(entity)).thenThrow(new IllegalArgumentException("Duplicate"));
        assertThrows(IllegalArgumentException.class, () -> service.create(entity));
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
        verifyNoInteractions(dao);
    }

    @Test
    void selectRejectsNullId() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.select(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao);
    }

    @Test
    void createRejectsNullEntity() {
        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.create(null));
        assertTrue(exception instanceof NullPointerException
                || exception instanceof IllegalArgumentException);
        verifyNoInteractions(dao);
    }
}
