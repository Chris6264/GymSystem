package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.dto.TraineeSummary;
import com.epam.training.domain.model.Trainer;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerUpdateRequest;
import com.epam.training.infrastructure.web.dto.response.TrainerProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerSummaryResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerUpdateResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", uses = TrainingTypeWebMapper.class, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TrainerWebMapper {

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "trainerId", ignore = true)
    @Mapping(target = "userName", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "specialization", source = "specializationId")
    Trainer toDomain(TrainerRegistrationRequest request);

    @Mapping(target = "active", source = "isActive")
    TrainerProfileUpdate toProfileUpdate(TrainerUpdateRequest request);

    @Mapping(target = "isActive", source = "active")
    TrainerProfileResponse toProfileResponse(TrainerProfile profile);

    @Mapping(target = "isActive", source = "active")
    TrainerUpdateResponse toUpdateResponse(TrainerProfile profile);

    @Mapping(target = "username", source = "userName")
    TrainerSummaryResponse toSummaryResponse(Trainer trainer);

    List<TrainerSummaryResponse> toSummaryResponseList(List<Trainer> trainers);

    TraineeSummaryResponse toSummaryResponse(TraineeSummary summary);

    default TrainingType toTrainingType(Long specializationId) {
        return new TrainingType(specializationId, null);
    }
}