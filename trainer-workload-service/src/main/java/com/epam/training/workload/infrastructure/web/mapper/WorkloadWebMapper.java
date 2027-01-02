package com.epam.training.workload.infrastructure.web.mapper;

import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.WorkloadChange;
import com.epam.training.workload.infrastructure.web.dto.request.WorkloadUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WorkloadWebMapper {
    @Mapping(target = "trainer", source = "request")
    @Mapping(target = "durationMinutes", source = "trainingDuration")
    WorkloadChange toDomain(WorkloadUpdateRequest request);

    default TrainerDetails toTrainerDetails(WorkloadUpdateRequest request) {
        return new TrainerDetails(request.trainerUsername(), request.trainerFirstName(), request.trainerLastName(), request.isActive());
    }
}