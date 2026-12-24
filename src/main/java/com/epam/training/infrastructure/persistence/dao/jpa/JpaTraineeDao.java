package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.dto.TraineeSummary;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.mapper.TraineeMapper;
import com.epam.training.infrastructure.persistence.mapper.TrainerMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.HashSet;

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

        entityManager.refresh(entity.getUser(), LockModeType.PESSIMISTIC_WRITE);

        TraineeMapper.updateEntity(trainee, entity);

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

    @Override
    public List<Trainer> updateTrainers(String traineeUsername, Set<String> trainerUsernames) {

        TraineeEntity trainee = findRequiredByUsername(traineeUsername);

        List<TrainerEntity> requestedTrainers = findTrainersByUsernames(trainerUsernames);

        validateAllTrainersExist(trainerUsernames, requestedTrainers);

        Set<Long> requestedTrainerIds = requestedTrainers
                .stream()
                .map(TrainerEntity::getTrainerId)
                .collect(Collectors.toSet());

        List<TrainerEntity> currentTrainers = new ArrayList<>(trainee.getTrainers());

        for (TrainerEntity current : currentTrainers) {
            if (!requestedTrainerIds.contains(current.getTrainerId())) {
                trainee.removeTrainer(current);
            }
        }

        Set<Long> currentTrainerIds = trainee.getTrainers()
                .stream()
                .map(TrainerEntity::getTrainerId)
                .collect(Collectors.toSet());

        for (TrainerEntity requested : requestedTrainers) {
            if (!currentTrainerIds.contains(requested.getTrainerId())) {
                trainee.addTrainer(requested);
            }
        }

        log.debug("Trainer assignments updated. Trainee ID: {}, Trainers: {}",trainee.getTraineeId(), trainee.getTrainers().size());

        return trainee.getTrainers()
                .stream()
                .map(TrainerMapper::toDomain)
                .sorted(Comparator.comparing(Trainer::getUserName))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TraineeSummary> findAssignedByTrainerUsername(String trainerUsername) {
        log.debug("Assigned trainees search requested");

        List<TraineeSummary> trainees = entityManager.createQuery("""
            SELECT te
            FROM TraineeEntity te
            JOIN FETCH te.user
            JOIN te.trainers tr
            WHERE tr.user.userName = :username
            ORDER BY te.user.userName
            """, TraineeEntity.class)
                .setParameter("username", trainerUsername)
                .getResultList()
                .stream()
                .map(trainee -> new TraineeSummary(
                        trainee.getUser().getUserName(),
                        trainee.getUser().getFirstName(),
                        trainee.getUser().getLastName())).toList();

        log.debug("Assigned trainees search completed. Results: {}", trainees.size());

        return trainees;
    }

    private TraineeEntity findRequired(Long id){

        TraineeEntity entity = entityManager.find(TraineeEntity.class,id);

        if(entity == null) {
            log.warn("Trainee not found. ID: {}", id);
            throw new ResourceNotFoundException("Trainee not found");
        }

        return entity;
    }

    private TraineeEntity findRequiredByUsername(String username) {
        return entityManager.createQuery("""
            SELECT te
            FROM TraineeEntity te
            WHERE te.user.userName = :username
            """, TraineeEntity.class)
                .setParameter("username", username)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));
    }

    private List<TrainerEntity> findTrainersByUsernames(Set<String> usernames) {
        if (usernames.isEmpty())return List.of();

        return entityManager.createQuery("""
            SELECT tr
            FROM TrainerEntity tr
            JOIN FETCH tr.user
            JOIN FETCH tr.specialization
            WHERE tr.user.userName IN :usernames
            """, TrainerEntity.class)
                .setParameter("usernames", usernames)
                .getResultList();
    }

    private void validateAllTrainersExist(Set<String> requestedUsernames, List<TrainerEntity> trainers) {
        Set<String> foundUsernames = trainers
                .stream()
                .map(trainer -> trainer.getUser().getUserName())
                .collect(Collectors.toSet());

        Set<String> missingUsernames = new HashSet<>(requestedUsernames);

        missingUsernames.removeAll(foundUsernames);

        if (!missingUsernames.isEmpty()) throw new ResourceNotFoundException("Trainers not found: " + missingUsernames);
    }
}