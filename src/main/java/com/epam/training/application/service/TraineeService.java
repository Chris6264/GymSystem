package com.epam.training.application.service;

import com.epam.training.application.port.in.TraineeCaseUse;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class TraineeService implements TraineeCaseUse {

    private TraineeDao traineeDao;

    @Autowired
    public void setTraineeDao(@Qualifier("traineeDaoImpl") TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Override
    public Trainee create(Trainee trainee) {
        return null;
    }

    @Override
    public Trainee update(Trainee trainee) {
        return null;
    }

    @Override
    public void delete(Long id) {}

    @Override
    public Optional<Trainee> select(Long id) {
        return Optional.empty();
    }
}
