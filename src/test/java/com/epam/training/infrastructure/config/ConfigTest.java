package com.epam.training.infrastructure.config;

import com.epam.training.application.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class ConfigTest {
    @Test
    void contextLoadsFacadeAndStorage() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            assertNotNull(context.getBean(GymFacade.class));
            assertNotSame(context.getBean("trainerStorage"), context.getBean("traineeStorage"));
            assertNotSame(context.getBean("trainerStorage"), context.getBean("trainingStorage"));
            assertNotSame(context.getBean("traineeStorage"), context.getBean("trainingStorage"));
        }
    }
}
