package com.epam.training.application.port.out;

import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.domain.model.Training;

import java.util.List;
import java.util.Optional;

public interface TrainingDao {
    Training create(Training training);

    Optional<Training> select(Long id);

    List<TrainingSummary> findByTraineeUsername(String username, TraineeTrainingCriteria criteria);

    List<TrainingSummary> findByTrainerUsername(String username, TrainerTrainingCriteria criteria);
}