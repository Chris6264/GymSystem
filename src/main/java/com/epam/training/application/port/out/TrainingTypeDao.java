package com.epam.training.application.port.out;

import com.epam.training.domain.model.TrainingType;
import java.util.List;

public interface TrainingTypeDao {
    List<TrainingType> findAll();
}