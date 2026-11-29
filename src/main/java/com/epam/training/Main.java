package com.epam.training;

import com.epam.training.infrastructure.config.Config;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

@Slf4j
public class Main {

    public static void main(String[] args) {

        log.info("Starting Gym System");

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            log.info("Gym System initialized successfully");
        }

        log.info("Gym System finished");
    }
}