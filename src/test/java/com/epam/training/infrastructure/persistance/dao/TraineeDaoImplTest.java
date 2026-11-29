package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.domain.model.Trainee;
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

class TraineeDaoImplTest {
    private TraineeDaoImpl dao;
    private Map<Long, Trainee> storage;
    private Trainee entity;

    @BeforeEach
    void setUp() {
        storage = new HashMap<>();
        dao = new TraineeDaoImpl();
        dao.setStorage(storage);
        entity = TestData.trainee();
    }

    @Test
    void createStoresEntity() {
        assertSame(entity, dao.create(entity));
        assertSame(entity, storage.get(1L));
    }

    @Test
    void duplicateDoesNotReplace() {
        dao.create(entity);
        Trainee duplicate = TestData.trainee();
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
        Trainee updated = TestData.trainee();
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

    @Test
    void deleteRemovesEntity() {
        storage.put(1L, entity);
        dao.delete(1L);
        assertTrue(storage.isEmpty());
    }

    @Test
    void deleteMissing() {
        assertThrows(IllegalArgumentException.class, () -> dao.delete(999L));
    }
}
