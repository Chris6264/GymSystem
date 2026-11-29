package com.epam.training.infrastructure.config;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.epam.training.support.TestData;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageConfigTest {
    @Test
    void createsIndependentEmptyMaps() {
        StorageConfig config = new StorageConfig();
        Map<Long, Trainer> trainers = config.trainerStorage();
        Map<Long, Trainee> trainees = config.traineeStorage();
        Map<Long, Training> trainings = config.trainingStorage();
        assertTrue(trainers.isEmpty());
        assertTrue(trainees.isEmpty());
        assertTrue(trainings.isEmpty());
        trainers.put(1L, TestData.trainer());
        assertTrue(trainees.isEmpty());
        assertTrue(trainings.isEmpty());
        assertNotSame(trainers, config.trainerStorage());
    }
}
