package com.epam.training.infrastructure.persistance.storage;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageBeanPostProcessorTest {
    @TempDir
    Path directory;

    private StorageBeanPostProcessor processor(String json) throws IOException {
        Path file = directory.resolve("initial.json");
        Files.writeString(file, json);
        StorageBeanPostProcessor processor = new StorageBeanPostProcessor();
        processor.setFilePath(file.toString());
        return processor;
    }

    @Test
    void loadsAllNamespaces() throws IOException {
        StorageBeanPostProcessor processor = processor("""
                {
                  "trainers": {"1": {"trainerId": 1, "userId": 2, "firstName": "Jane", "lastName": "Smith", "specialization": {"trainingTypeId": 1, "trainingTypeName": "Cardio"}}},
                  "trainees": {"1": {"traineeId": 1, "userId": 1, "firstName": "John", "lastName": "Smith", "dateOfBirth": "2000-05-15"}},
                  "trainings": {"1": {"trainingId": 1, "trainerId": 1, "traineeId": 1, "trainingName": "Cardio", "trainingType": {"trainingTypeId": 1, "trainingTypeName": "Cardio"}, "trainingDate": "2026-01-01", "trainingDuration": "PT1H"}}
                }
                """);
        Map<Long, Trainer> trainers = new HashMap<>();
        Map<Long, Trainee> trainees = new HashMap<>();
        Map<Long, Training> trainings = new HashMap<>();
        assertSame(trainers, processor.postProcessAfterInitialization(trainers, "trainerStorage"));
        assertSame(trainees, processor.postProcessAfterInitialization(trainees, "traineeStorage"));
        assertSame(trainings, processor.postProcessAfterInitialization(trainings, "trainingStorage"));
        assertEquals(1L, trainers.get(1L).getTrainerId());
        assertEquals(LocalDate.of(2000, 5, 15), trainees.get(1L).getDateOfBirth());
        assertEquals(Duration.ofHours(1), trainings.get(1L).getTrainingDuration());
    }

    @Test
    void ignoresOtherBeans() {
        StorageBeanPostProcessor processor = new StorageBeanPostProcessor();
        Object bean = new Object();
        assertSame(bean, processor.postProcessAfterInitialization(bean, "unrelated"));
    }

    @Test
    void rejectsMissingFile() {
        StorageBeanPostProcessor processor = new StorageBeanPostProcessor();
        processor.setFilePath(directory.resolve("missing.json").toString());
        assertThrows(IllegalStateException.class, () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainerStorage"));
    }

    @Test
    void rejectsMalformedJson() throws IOException {
        StorageBeanPostProcessor processor = processor("{invalid");
        assertThrows(IllegalStateException.class, () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainerStorage"));
    }

    @Test
    void rejectsMissingNamespace() throws IOException {
        StorageBeanPostProcessor processor = processor("{}");
        assertThrows(IllegalStateException.class, () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainerStorage"));
    }

    @Test
    void rejectsInvalidNamespaceData() throws IOException {
        StorageBeanPostProcessor processor = processor("{\"trainers\": 42}");
        assertThrows(IllegalStateException.class, () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainerStorage"));
    }
}
