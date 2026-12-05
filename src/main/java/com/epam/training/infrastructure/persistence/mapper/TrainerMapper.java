package com.epam.training.infrastructure.persistence.mapper;

import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;

public class TrainerMapper {

    public static TrainerEntity toEntity(Trainer domain, TrainingTypeEntity specialization) {
        return new TrainerEntity(
                UserMapper.toEntity(domain),
                specialization
        );
    }

    public static Trainer toDomain(TrainerEntity entity) {
        Trainer trainer = new Trainer();

        UserMapper.mapToDomain(entity.getUser(), trainer);

        trainer.setTrainerId(entity.getTrainerId());

        trainer.setSpecialization(TrainingTypeMapper.toDomain(entity.getSpecialization()));

        return trainer;
    }

    public static void updateEntity(Trainer domain, TrainerEntity entity, TrainingTypeEntity specialization) {
        UserMapper.updateEntity(domain, entity.getUser());

        entity.setSpecialization(specialization);
    }
}