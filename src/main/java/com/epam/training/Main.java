package com.epam.training;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.config.Config;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {
        ApplicationContext context = new AnnotationConfigApplicationContext(Config.class);
        GymFacade gymFacade = context.getBean(GymFacade.class);
        testCredentialsGeneration(gymFacade);
    }

    private static void testCredentialsGeneration(GymFacade gymFacade) {

        System.out.println("\n===== CREDENTIALS GENERATION =====");

        System.out.println("\nExisting trainer:");

        gymFacade.selectTrainer(1L).ifPresent(System.out::println);

        Trainer firstTrainer = new Trainer(
                8L,
                "John",
                "Smith",
                null,
                null,
                true,
                4L,
                new TrainingType(1L, "Cardio")
        );

        gymFacade.createTrainer(firstTrainer);

        System.out.println("\nFirst trainer:");
        System.out.println(firstTrainer);

        Trainee newTrainee = new Trainee(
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

        gymFacade.createTrainee(newTrainee);

        System.out.println("\nFirst trainee:");
        System.out.println(newTrainee);

        Trainer secondTrainer = new Trainer(
                10L,
                "John",
                "Smith",
                null,
                null,
                true,
                5L,
                new TrainingType(2L, "Strength")
        );

        gymFacade.createTrainer(secondTrainer);

        System.out.println("\nSecond trainer:");
        System.out.println(secondTrainer);

        System.out.println("\n===== RESULTS =====");

        System.out.println("Trainer 1 username: " + firstTrainer.getUserName());

        System.out.println("Trainee username: " + newTrainee.getUserName());

        System.out.println("Trainer 2 username: " + secondTrainer.getUserName());

        System.out.println("\n===== PASSWORD VALIDATION =====");

        System.out.println("Trainer 1: " + (firstTrainer.getPassword().length() == 10));

        System.out.println("Trainee: " + (newTrainee.getPassword().length() == 10));

        System.out.println("Trainer 2: " + (secondTrainer.getPassword().length() == 10));
    }
}