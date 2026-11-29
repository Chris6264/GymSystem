package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.User;
import com.epam.training.support.TestData;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerDaoImplTest {
    private TrainerDaoImpl dao;
    private Map<Long, Trainer> storage;
    private Trainer entity;

    @BeforeEach
    void setUp() {
        storage = new HashMap<>();
        dao = new TrainerDaoImpl();
        dao.setStorage(storage);
        entity = TestData.trainer();
    }

    @Test
    void createStoresEntity() {
        assertSame(entity, dao.create(entity));
        assertSame(entity, storage.get(1L));
    }

    @Test
    void duplicateDoesNotReplace() {
        dao.create(entity);
        Trainer duplicate = TestData.trainer();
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

    @Test
    void updateReplacesEntity() {
        storage.put(1L, entity);
        Trainer updated = TestData.trainer();
        assertSame(updated, dao.update(updated));
        assertSame(updated, storage.get(1L));
    }

    @Test
    void updateMissingDoesNotInsert() {
        assertThrows(IllegalArgumentException.class, () -> dao.update(entity));
        assertTrue(storage.isEmpty());
    }

    @Test
    void usernameExists() {
        storage.put(1L, entity);
        assertTrue(dao.existsByUsername(entity.getUserName()));
        assertFalse(dao.existsByUsername("Unknown.User"));
    }

    @Test
    void usernameAbsentInEmptyMap() {
        assertFalse(dao.existsByUsername("Unknown.User"));
    }
}
