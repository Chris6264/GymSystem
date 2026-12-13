package com.epam.training.infrastructure.web.mapper;

import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TraineeWebMapper {
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "traineeId", ignore = true)
    @Mapping(target = "userName", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "active", constant = "true")
    Trainee toDomain(TraineeRegistrationRequest request);
}