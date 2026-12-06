package com.epam.training.infrastructure.persistence.mapper;

import com.epam.training.domain.model.User;
import com.epam.training.infrastructure.persistence.entity.UserEntity;

public class UserMapper {
    public static UserEntity toEntity(User domain) {
        return new UserEntity(
                domain.getFirstName(),
                domain.getLastName(),
                domain.getUserName(),
                domain.getPassword(),
                domain.isActive()
        );
    }

    public static void updateEntity(User domain, UserEntity entity) {
        entity.setFirstName(domain.getFirstName());
        entity.setLastName(domain.getLastName());
        entity.setUserName(domain.getUserName());
        entity.setPassword(domain.getPassword());
        entity.setActive(domain.isActive());
    }

    public static void mapToDomain(UserEntity entity, User domain) {
        domain.setUserId(entity.getUserId());
        domain.setFirstName(entity.getFirstName());
        domain.setLastName(entity.getLastName());
        domain.setUserName(entity.getUserName());
        domain.setPassword(entity.getPassword());
        domain.setActive(entity.isActive());
    }
}