package com.epam.training.application.port.in;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.domain.model.TrainingType;
import java.util.List;

public interface TrainingTypeUseCase {
    List<TrainingType> getTrainingTypes(AuthenticationRequest request);
}