package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingDaoImplTest {
    private TrainingDaoImpl dao;
    private Map<Long, Training> storage;
    private Training entity;

    @BeforeEach
    void setUp() {
        storage = new HashMap<>();
        dao = new TrainingDaoImpl();
        dao.setStorage(storage);
        entity = TestData.training();
    }

    @Test
    void createStoresEntity() {
        assertSame(entity, dao.create(entity));
        assertSame(entity, storage.get(1L));
    }

    @Test
    void duplicateDoesNotReplace() {
        dao.create(entity);
        Training duplicate = TestData.training();
        assertThrows(IllegalArgumentException.class, () -> dao.create(duplicate));
        assertSame(entity, storage.get(1L));
    }

    @Test
    void selectExisting() {
        storage.put(1L, entity);
        assertSame(entity, dao.select(1L).orElseThrow());
    }

    @Test
    void selectMissing() {
        assertTrue(dao.select(999L).isEmpty());
    }
}
