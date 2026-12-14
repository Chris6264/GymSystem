package com.epam.training.application.port.in;

import com.epam.training.application.dto.*;
import com.epam.training.domain.model.Training;
import java.util.List;
import java.util.Optional;

public interface TrainingUseCase {
    Training create(AuthenticationRequest request, TrainingCreationRequest training);

    Optional<Training> select(AuthenticationRequest request, Long trainingId);

    List<TrainingSummary> getTraineeTrainings(AuthenticationRequest request, String username, TraineeTrainingCriteria criteria);

    List<TrainingSummary> getTrainerTrainings(AuthenticationRequest request, String username, TrainerTrainingCriteria criteria);
}