package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.port.in.TrainingTypeUseCase;
import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.TrainingType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
public class TrainingTypeService implements TrainingTypeUseCase {

    private TrainingTypeDao trainingTypeDao;
    private AuthenticationGuard authenticationGuard;

    @Autowired
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }

    @Autowired
    public void setAuthenticationGuard(AuthenticationGuard authenticationGuard) {
        this.authenticationGuard = authenticationGuard;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingType> getTrainingTypes(AuthenticationRequest request) {
        log.debug("Training types search requested");

        authenticationGuard.requireUser(request);

        List<TrainingType> trainingTypes = trainingTypeDao.findAll();

        log.debug("Training types search completed. Results: {}", trainingTypes.size());

        return trainingTypes;
    }
}