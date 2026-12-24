package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.dto.TrainerSummary;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;
import com.epam.training.infrastructure.persistence.mapper.TrainerMapper;
import com.epam.training.infrastructure.persistence.mapper.TrainingTypeMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Slf4j
@Repository("jpaTrainerDao")
@Transactional
public class JpaTrainerDao implements TrainerDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Trainer create(Trainer trainer) {
        TrainingTypeEntity specialization = findSpecialization(trainer.getSpecialization().getTrainingTypeId());

        TrainerEntity entity = TrainerMapper.toEntity(trainer, specialization);

        entityManager.persist(entity);

        return TrainerMapper.toDomain(entity);
    }

    @Override
    public Trainer update(Trainer trainer) {
        TrainerEntity entity = entityManager.find(TrainerEntity.class, trainer.getTrainerId());

        if (entity == null) {
            log.warn("Cannot update trainer. ID: {} not found", trainer.getTrainerId());
            throw new ResourceNotFoundException("Trainer not found");
        }

        entityManager.refresh(entity.getUser(), LockModeType.PESSIMISTIC_WRITE);

        TrainerMapper.updateEntity(trainer, entity);

        return TrainerMapper.toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainer> select(Long id) {
        return Optional.ofNullable(entityManager.find(TrainerEntity.class,id)).map(TrainerMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainer> selectByUsername(String username) {
        return entityManager.createQuery("""
        SELECT t
        FROM TrainerEntity t
        JOIN FETCH t.user
        JOIN FETCH t.specialization
        WHERE t.user.userName = :username
        """, TrainerEntity.class)
                .setParameter("username",username)
                .getResultList()
                .stream()
                .findFirst()
                .map(TrainerMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        Long count = entityManager.createQuery("""
        SELECT COUNT(t)
        FROM TrainerEntity t
        WHERE t.user.userName = :username
        """,Long.class)
                .setParameter("username",username)
                .getSingleResult();

        return count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> findActiveUnassignedByTraineeUsername(String traineeUsername) {
        List<Trainer> trainers = entityManager.createQuery("""
            SELECT tr
            FROM TrainerEntity tr
            JOIN FETCH tr.user
            JOIN FETCH tr.specialization
            WHERE tr.user.active = true
            AND NOT EXISTS (
                SELECT te.traineeId
                FROM TraineeEntity te
                JOIN te.trainers assigned
                WHERE te.user.userName = :username
                AND assigned.trainerId = tr.trainerId
            )
            ORDER BY tr.user.userName
            """, TrainerEntity.class)
                .setParameter("username", traineeUsername)
                .getResultList()
                .stream()
                .map(TrainerMapper::toDomain)
                .toList();

        log.debug("Active unassigned trainers search completed. Results: {}", trainers.size());

        return trainers;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerSummary> findAssignedByTraineeUsername(String traineeUsername) {
        log.debug("Assigned trainers search requested");

        List<TrainerSummary> trainers = entityManager.createQuery("""
            SELECT tr
            FROM TrainerEntity tr
            JOIN FETCH tr.user
            JOIN FETCH tr.specialization
            JOIN tr.trainees te
            WHERE te.user.userName = :username
            ORDER BY tr.user.userName
            """, TrainerEntity.class)
                .setParameter("username", traineeUsername)
                .getResultList()
                .stream()
                .map(trainer -> new TrainerSummary(
                        trainer.getUser().getUserName(),
                        trainer.getUser().getFirstName(),
                        trainer.getUser().getLastName(),
                        TrainingTypeMapper.toDomain(trainer.getSpecialization()))).toList();

        log.debug("Assigned trainers search completed. Results: {}", trainers.size());

        return trainers;
    }

    private TrainingTypeEntity findSpecialization(Long id) {
        TrainingTypeEntity specialization = entityManager.find(TrainingTypeEntity.class,id);

        if (specialization == null) {
            log.warn("Training type not found. ID: {}", id);
            throw new ResourceNotFoundException("Training type not found");
        }

        return specialization;
    }
}
