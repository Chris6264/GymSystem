package com.epam.training.infrastructure.web.mapper;

import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.web.dto.response.TrainingTypeResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TrainingTypeWebMapper {
    TrainingTypeResponse toResponse(TrainingType trainingType);
}