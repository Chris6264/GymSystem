package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;
import com.epam.training.infrastructure.persistence.mapper.TrainingMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Repository("jpaTrainingDao")
@Transactional
public class JpaTrainingDao implements TrainingDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Training create(Training training) {

        TraineeEntity trainee = findRequired(TraineeEntity.class,training.getTraineeId());

        TrainerEntity trainer = findRequired(TrainerEntity.class, training.getTrainerId());

        TrainingTypeEntity trainingType = findRequired(TrainingTypeEntity.class, training.getTrainingType().getTrainingTypeId());

        TrainingEntity entity = TrainingMapper.toEntity(training,trainee,trainer,trainingType);

        entityManager.persist(entity);

        return TrainingMapper.toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> select(Long id) {
        return Optional.ofNullable(entityManager.find(TrainingEntity.class, id)) .map(TrainingMapper::toDomain);
    }

    private <T> T findRequired(Class<T> entityClass, Long id){

        T entity = entityManager.find(entityClass, id);

        if (entity == null){
            log.warn("{} not found. ID: {}", entityClass.getSimpleName(), id);
            throw new IllegalArgumentException(entityClass.getSimpleName() + " not found. ID: " + id);
        }

        return entity;
    }
}