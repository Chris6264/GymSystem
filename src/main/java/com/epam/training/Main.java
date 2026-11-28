package com.epam.training;

import com.epam.training.application.facade.GymFacade;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.infrastructure.config.Config;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {

    public static void main(String[] args) {

        try (var context =
                     new AnnotationConfigApplicationContext(Config.class)) {

            GymFacade gymFacade = context.getBean(GymFacade.class);

            System.out.println(
                    gymFacade.selectTrainer(1L).isPresent());

            System.out.println(
                    gymFacade.selectTrainee(4L).isPresent());

            System.out.println(
                    gymFacade.selectTraining(1L).isPresent());
        }
    }
}