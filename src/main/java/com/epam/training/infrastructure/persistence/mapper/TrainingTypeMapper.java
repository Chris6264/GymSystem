package com.epam.training.infrastructure.persistence.mapper;

import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;

public class TrainingTypeMapper {

    public static TrainingType toDomain(TrainingTypeEntity entity) {
        return new TrainingType(
                entity.getTrainingTypeId(),
                entity.getTrainingTypeName()
        );
    }
}