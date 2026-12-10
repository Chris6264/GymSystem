package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;
import com.epam.training.infrastructure.persistence.mapper.TrainingTypeMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Slf4j
@Repository
@Transactional(readOnly = true)
public class JpaTrainingTypeDao implements TrainingTypeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<TrainingType> findAll() {
        log.debug("Training types search requested");

        List<TrainingType> trainingTypes = entityManager
                .createQuery("""
                        SELECT tt
                        FROM TrainingTypeEntity tt
                        ORDER BY tt.trainingTypeId
                        """, TrainingTypeEntity.class)
                .getResultList()
                .stream()
                .map(TrainingTypeMapper::toDomain)
                .toList();

        log.debug("Training types search completed. Results: {}", trainingTypes.size());

        return trainingTypes;
    }
}