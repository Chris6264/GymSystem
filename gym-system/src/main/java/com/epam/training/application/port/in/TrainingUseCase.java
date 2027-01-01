package com.epam.training.application.port.in;

import com.epam.training.application.dto.*;
import com.epam.training.domain.model.Training;
import java.util.List;
import java.util.Optional;

public interface TrainingUseCase {
    Training create(AuthenticatedUser user, TrainingCreationRequest training);

    Optional<Training> select(AuthenticatedUser user, Long trainingId);

    List<TrainingSummary> getTraineeTrainings(AuthenticatedUser user, String username, TraineeTrainingCriteria criteria);

    List<TrainingSummary> getTrainerTrainings(AuthenticatedUser user, String username, TrainerTrainingCriteria criteria);
}