package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.port.in.TrainingTypeUseCase;
import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.TrainingType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TrainingTypeService implements TrainingTypeUseCase {

    private final TrainingTypeDao trainingTypeDao;
    private final AuthenticationGuard authenticationGuard;

    @Override
    public List<TrainingType> getTrainingTypes(AuthenticatedUser user) {
        log.debug("Training types search requested");

        authenticationGuard.requireUser(user);

        List<TrainingType> trainingTypes = trainingTypeDao.findAll();

        log.debug("Training types search completed. Results: {}", trainingTypes.size());

        return trainingTypes;
    }
}