package com.epam.training.infrastructure.persistence.storage;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import java.io.File;
import java.io.IOException;
import java.util.Map;

@Slf4j
@Component
public class StorageBeanPostProcessor implements BeanPostProcessor {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private String filePath;

    @Value("${storage.file.path}")
    public void setFilePath(String filePath) { this.filePath = filePath; }

    @SuppressWarnings("unchecked")
    private <K, V> void initializeStorage(Object bean, String namespace, TypeReference<Map<K, V>> typeReference) {
        log.debug("Initializing storage. Namespace: {}", namespace);

        Map<K, V> storage = (Map<K, V>) bean;

        JsonNode root = readData();

        Map<K, V> data;

        try {
            data = objectMapper.convertValue(root.required(namespace), typeReference);
        } catch (IllegalArgumentException e) {
            log.error("Failed to deserialize storage. Namespace: {}", namespace);
            throw new IllegalStateException("Error initializing storage: " + namespace, e);
        }

        storage.putAll(data);

        log.info("Storage initialized successfully. Namespace: {}, records: {}", namespace, storage.size());
    }

    private JsonNode readData() {

        log.debug("Reading storage file. Path: {}", filePath);

        try {
            return objectMapper.readTree(new File(filePath));
        } catch (IOException e) {
            log.error("Failed to read storage file. Path: {}", filePath);
            throw new IllegalStateException("Error reading storage file", e);
        }
    }

    @Override
    public @Nullable Object postProcessAfterInitialization(@NonNull Object bean, String beanName) throws BeansException {
        switch (beanName) {
            case "trainerStorage":
                initializeStorage(bean, "trainers", new TypeReference<Map<Long, Trainer>>() {});
                break;

            case "traineeStorage":
                initializeStorage(bean, "trainees", new TypeReference<Map<Long, Trainee>>() {});
                break;

            case "trainingStorage":
                initializeStorage(bean, "trainings", new TypeReference<Map<Long, Training>>() {});
                break;
        }

        return bean;
    }
}