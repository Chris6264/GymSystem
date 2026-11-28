package com.epam.training;

import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.infrastructure.config.Config;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {

    public static void main(String[] args) {

        try (var context =
                     new AnnotationConfigApplicationContext(Config.class)) {

            TrainerDao trainerDao = context.getBean(TrainerDao.class);
            TraineeDao traineeDao = context.getBean(TraineeDao.class);
            TrainingDao trainingDao = context.getBean(TrainingDao.class);

            System.out.println(
                    trainerDao.select(1L).isPresent());

            System.out.println(
                    traineeDao.select(4L).isPresent());

            System.out.println(
                    trainingDao.select(1L).isPresent());
        }
    }
}