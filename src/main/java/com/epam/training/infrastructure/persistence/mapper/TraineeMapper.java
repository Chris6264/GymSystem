package com.epam.training.infrastructure.persistence.mapper;

import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;

public class TraineeMapper {
    public static TraineeEntity toEntity(Trainee domain) {
        return new TraineeEntity(
                UserMapper.toEntity(domain),
                domain.getDateOfBirth(),
                domain.getAddress()
        );
    }

    public static Trainee toDomain(TraineeEntity entity) {
        Trainee trainee = new Trainee();

        UserMapper.mapToDomain(entity.getUser(), trainee);

        trainee.setTraineeId(entity.getTraineeId());
        trainee.setDateOfBirth(entity.getDateOfBirth());
        trainee.setAddress(entity.getAddress());

        return trainee;
    }

    public static void updateEntity(Trainee domain, TraineeEntity entity) {
        UserMapper.updateEntity(domain, entity.getUser());

        entity.setDateOfBirth(domain.getDateOfBirth());
        entity.setAddress(domain.getAddress());
    }
}