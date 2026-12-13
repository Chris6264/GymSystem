package com.epam.training.infrastructure.web.mapper;

import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TrainerWebMapper {
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "trainerId", ignore = true)
    @Mapping(target = "userName", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "specialization", source = "specializationId")
    Trainer toDomain(TrainerRegistrationRequest request);

    default TrainingType toTrainingType(Long specializationId) {
        return new TrainingType(specializationId, null);
    }
}