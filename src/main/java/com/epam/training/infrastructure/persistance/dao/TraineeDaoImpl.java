package com.epam.training.infrastructure.persistance.dao;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;
import java.util.Map;
import java.util.Optional;

@Repository
public class TraineeDaoImpl implements TraineeDao {

    private Map<Long, Trainee> storage;

    @Autowired
    public void setStorage(@Qualifier("traineeStorage") Map<Long, Trainee> storage) {
        this.storage = storage;
    }

    @Override
    public Trainee create(Trainee trainee) {
        if(storage.putIfAbsent(trainee.getTraineeId(),trainee) != null) {
            throw new IllegalArgumentException("Trainee already exists");
        }

        return trainee;
    }

    @Override
    public Trainee update(Trainee trainee) {
        if (storage.replace(trainee.getTraineeId(),trainee) == null){
            throw new IllegalArgumentException("Trainee not found");
        }

        return trainee;
    }

    @Override
    public void delete(Long id) { storage.remove(id); }

    @Override
    public Optional<Trainee> select(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public boolean existsByUsername(String username) {
        return storage.values()
                .stream()
                .anyMatch(trainee ->
                        username.equals(trainee.getUserName()));
    }
}
