package com.epam.training.domain.service;

import com.epam.training.domain.model.Trainer;

public class TrainerValidationService {
    public static void validateTrainer(Trainer trainer) {
        UserValidationService.validateUser(trainer);

        if (trainer.getSpecialization() == null) {
            throw new IllegalArgumentException("Specialization cannot be null");
        }
    }

    public static void validateTrainerId(Long id){
        if (id == null || id <= 0) throw new IllegalArgumentException("User ID must be a positive number");
    }
}