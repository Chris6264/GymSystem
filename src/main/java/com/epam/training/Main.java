package com.epam.training;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.config.Config;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {

        try (var context =
                     new AnnotationConfigApplicationContext(Config.class)) {

            GymFacade gymFacade = context.getBean(GymFacade.class);

            testCredentialsGeneration(gymFacade);
        }
    }

    private static void testCredentialsGeneration(GymFacade gymFacade) {

        System.out.println("\n===== CREDENTIALS GENERATION =====");

        System.out.println("\nExisting trainer:");

        gymFacade.selectTrainer(1L)
                .ifPresent(System.out::println);

        Trainer trainer1 = new Trainer(
                8L,
                "John",
                "Smith",
                null,
                null,
                true,
                4L,
                new TrainingType(1L, "Cardio")
        );

        gymFacade.createTrainer(trainer1);

        System.out.println("\nFirst trainer:");
        System.out.println(trainer1);

        Trainee trainee = new Trainee(
                9L,
                "John",
                "Smith",
                null,
                null,
                true,
                5L,
                LocalDate.of(2000, 5, 15),
                "100 Main Street"
        );

        gymFacade.createTrainee(trainee);

        System.out.println("\nFirst trainee:");
        System.out.println(trainee);

        Trainer trainer2 = new Trainer(
                10L,
                "John",
                "Smith",
                null,
                null,
                true,
                5L,
                new TrainingType(2L, "Strength")
        );

        gymFacade.createTrainer(trainer2);

        System.out.println("\nSecond trainer:");
        System.out.println(trainer2);

        System.out.println("\n===== RESULTS =====");

        System.out.println("Trainer 1 username: "
                + trainer1.getUserName());

        System.out.println("Trainee username: "
                + trainee.getUserName());

        System.out.println("Trainer 2 username: "
                + trainer2.getUserName());

        System.out.println("\n===== PASSWORD VALIDATION =====");

        System.out.println("Trainer 1: "
                + (trainer1.getPassword().length() == 10));

        System.out.println("Trainee: "
                + (trainee.getPassword().length() == 10));

        System.out.println("Trainer 2: "
                + (trainer2.getPassword().length() == 10));
    }
}