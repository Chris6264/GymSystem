package com.epam.training.infrastructure.persistance.storage;

import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Training;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import java.io.File;
import java.io.IOException;
import java.util.Map;

@Component
public class StorageBeanPostProcessor implements BeanPostProcessor {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private String filePath;

    @Value("${storage.file.path}")
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    @SuppressWarnings("unchecked")
    private <K,V> void initializeStorage(Object bean, String namespace, TypeReference<Map<K, V>> typeReference){
        Map<K, V> storage = (Map<K, V>) bean;

        Map<K,V> data = objectMapper.convertValue(readData().required(namespace),typeReference);

        storage.putAll(data);

        System.out.println("Initialized " + namespace + ": " + storage.size());
    }

    private JsonNode readData(){
        try {
            return objectMapper.readTree(new File(filePath));
        } catch (IOException e) {
            throw new IllegalStateException("Error reading storage file", e);
        }
    }

    @Override
    public @Nullable Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        switch (beanName){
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