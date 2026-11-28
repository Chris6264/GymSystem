package com.epam.training;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.config.Config;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {

    public static void main(String[] args) {

        try (var context =
                     new AnnotationConfigApplicationContext(Config.class)) {

            GymFacade gymFacade = context.getBean(GymFacade.class);

            gymFacade.selectTrainer(1L)
                    .ifPresent(System.out::println);

            gymFacade.selectTrainee(1L)
                    .ifPresent(System.out::println);

            gymFacade.selectTraining(1L)
                    .ifPresent(System.out::println);
        }
    }
}