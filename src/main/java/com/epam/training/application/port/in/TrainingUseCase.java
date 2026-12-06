package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.domain.model.Training;
import java.util.List;
import java.util.Optional;

public interface TrainingUseCase {
    Training create(AuthenticationRequest request, TrainingCreationRequest training);
    Optional<Training> select(AuthenticationRequest request, Long trainingId);
    List<Training> getTraineeTrainings(AuthenticationRequest request, TraineeTrainingCriteria criteria);
    List<Training> getTrainerTrainings(AuthenticationRequest request, TrainerTrainingCriteria criteria);
}
