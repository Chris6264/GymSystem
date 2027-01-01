package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.*;
import com.epam.training.infrastructure.web.dto.request.*;
import com.epam.training.infrastructure.web.dto.response.TraineeTrainingResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerTrainingResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import java.time.Duration;
import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TrainingWebMapper {

    TrainingCreationRequest toCreationRequest(AddTrainingRequest request);

    TraineeTrainingCriteria toCriteria(TraineeTrainingFilterRequest request);

    TrainerTrainingCriteria toCriteria(TrainerTrainingFilterRequest request);

    TraineeTrainingResponse toTraineeResponse(TrainingSummary training);

    TrainerTrainingResponse toTrainerResponse(TrainingSummary training);

    List<TraineeTrainingResponse> toTraineeResponseList(List<TrainingSummary> trainings);

    List<TrainerTrainingResponse> toTrainerResponseList(List<TrainingSummary> trainings);

    default Duration toDuration(Long minutes) {
        return minutes == null ? null : Duration.ofMinutes(minutes);
    }

    default Long toMinutes(Duration duration) {
        return duration == null ? null : duration.toMinutes();
    }
}