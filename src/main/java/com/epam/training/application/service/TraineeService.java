package com.epam.training.application.service;

import com.epam.training.application.port.in.TraineeUseCase;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.service.IdValidationService;
import com.epam.training.domain.service.TraineeValidationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TraineeService implements TraineeUseCase {

    private TraineeDao traineeDao;
    private UserCredentialsService userCredentialsService;

    @Autowired
    public void setUserCredentialsService(UserCredentialsService userCredentialsService) {
        this.userCredentialsService = userCredentialsService;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Override
    public Trainee create(Trainee trainee) {
        TraineeValidationService.validateTrainee(trainee);
        userCredentialsService.generateCredentials(trainee);
        return traineeDao.create(trainee);
    }

    @Override
    public Trainee update(Trainee trainee) {
        TraineeValidationService.validateTrainee(trainee);

        Trainee existingTrainee = traineeDao
                .select(trainee.getTraineeId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Trainee not found"));

        userCredentialsService.updateCredentials(existingTrainee, trainee);

        trainee.setUserId(existingTrainee.getUserId());

        return traineeDao.update(trainee);
    }

    @Override
    public void delete(Long id) {
        IdValidationService.validateId(id, "Trainee ID");
        traineeDao.delete(id);
    }

    @Override
    public Optional<Trainee> select(Long id) {
        IdValidationService.validateId(id, "Trainee ID");
        return traineeDao.select(id);
    }
}