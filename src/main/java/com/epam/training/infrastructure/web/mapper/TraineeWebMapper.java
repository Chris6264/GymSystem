package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.TraineeProfile;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.application.dto.TrainerSummary;
import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerAssignmentUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerReferenceRequest;
import com.epam.training.infrastructure.web.dto.response.TraineeProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeUpdateResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", uses = TrainingTypeWebMapper.class, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TraineeWebMapper {

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "traineeId", ignore = true)
    @Mapping(target = "userName", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "active", constant = "true")
    Trainee toDomain(TraineeRegistrationRequest request);

    @Mapping(target = "active", source = "isActive")
    TraineeProfileUpdate toProfileUpdate(TraineeUpdateRequest request);

    @Mapping(target = "isActive", source = "active")
    TraineeProfileResponse toProfileResponse(TraineeProfile profile);

    @Mapping(target = "isActive", source = "active")
    TraineeUpdateResponse toUpdateResponse(TraineeProfile profile);

    @Mapping(target = "trainerUsernames", source = "trainers")
    TrainerAssignmentRequest toAssignmentRequest(TrainerAssignmentUpdateRequest request);

    default String toUsername(TrainerReferenceRequest trainer) {
        return trainer.username();
    }

    TrainerSummaryResponse toSummaryResponse(TrainerSummary summary);
}