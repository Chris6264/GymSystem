package com.epam.training.infrastructure.persistence.mapper;

import com.epam.training.domain.model.Training;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;

public class TrainingMapper {
    public static TrainingEntity toEntity(Training domain, TraineeEntity trainee, TrainerEntity trainer, TrainingTypeEntity trainingType) {
        return new TrainingEntity(
                trainee,
                trainer,
                domain.getTrainingName(),
                trainingType,
                domain.getTrainingDate(),
                domain.getTrainingDuration()
        );
    }

    public static Training toDomain(TrainingEntity entity) {
        return new Training(
                entity.getTrainingId(),
                entity.getTrainee().getTraineeId(),
                entity.getTrainer().getTrainerId(),
                entity.getTrainingName(),
                TrainingTypeMapper.toDomain(entity.getTrainingType()),
                entity.getTrainingDate(),
                entity.getTrainingDuration()
        );
    }
}