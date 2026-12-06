package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;
import com.epam.training.infrastructure.persistence.mapper.TraineeMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Repository("jpaTraineeDao")
@Transactional
public class JpaTraineeDao implements TraineeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Trainee create(Trainee trainee) {

        TraineeEntity entity = TraineeMapper.toEntity(trainee);

        entityManager.persist(entity);

        return TraineeMapper.toDomain(entity);
    }

    @Override
    public Trainee update(Trainee trainee) {

        TraineeEntity entity = findRequired(trainee.getTraineeId());

        TraineeMapper.updateEntity(trainee,entity);

        return TraineeMapper.toDomain(entity);
    }

    @Override
    public void delete(Long id) {

        TraineeEntity entity = findRequired(id);

        entityManager.remove(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> select(Long id) {
        return Optional.ofNullable(entityManager.find(TraineeEntity.class,id)).map(TraineeMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> selectByUsername(String username) {
        return entityManager.createQuery("""
                SELECT t
                    FROM TraineeEntity t
                    JOIN FETCH t.user
                    WHERE t.user.userName = :username
                    """, TraineeEntity.class)
                    .setParameter("username", username)
                    .getResultList()
                    .stream()
                    .findFirst()
                    .map(TraineeMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        Long count = entityManager.createQuery("""
        SELECT COUNT(t)
        FROM TraineeEntity t
        WHERE t.user.userName = :username
       """, Long.class)
                .setParameter("username",username)
                .getSingleResult();

        return count > 0;
    }

    private TraineeEntity findRequired(Long id){

        TraineeEntity entity = entityManager.find(TraineeEntity.class,id);

        if(entity == null) {
            log.warn("Trainee not found. ID: {}", id);
            throw new IllegalArgumentException("Trainee not found");
        }

        return entity;
    }
}