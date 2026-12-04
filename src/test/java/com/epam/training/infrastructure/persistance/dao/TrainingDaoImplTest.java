package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

        assertThrows(IllegalArgumentException.class,
                () -> dao.create(duplicate));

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
    void deleteByTraineeIdRemovesOnlyAssociatedTrainings() {
        Training first = createTraining(1L, 1L, 2L);
        Training second = createTraining(2L, 1L, 3L);
        Training unrelated = createTraining(3L, 2L, 1L);

        dao.create(first);
        dao.create(second);
        dao.create(unrelated);

        dao.deleteByTraineeId(1L);

        assertTrue(dao.select(1L).isEmpty());
        assertTrue(dao.select(2L).isEmpty());
        assertSame(unrelated, dao.select(3L).orElseThrow());
        assertEquals(1, storage.size());
    }

    @Test
    void deleteByTraineeIdWithoutMatchesPreservesStorage() {
        Training training = createTraining(1L, 2L, 3L);

        dao.create(training);

        dao.deleteByTraineeId(999L);

        assertSame(training, dao.select(1L).orElseThrow());
        assertEquals(1, storage.size());
    }

    @Test
    void deleteByTraineeIdWithEmptyStorageDoesNothing() {
        dao.deleteByTraineeId(1L);

        assertTrue(storage.isEmpty());
    }

    private Training createTraining(
            Long trainingId, Long traineeId, Long trainerId) {

        Training training = TestData.training();

        training.setTrainingId(trainingId);
        training.setTraineeId(traineeId);
        training.setTrainerId(trainerId);

        return training;
    }
}