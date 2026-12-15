package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.TrainingDao;
import com.epam.training.domain.model.Training;
import com.epam.training.infrastructure.persistence.entity.TraineeEntity;
import com.epam.training.infrastructure.persistence.entity.TrainerEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingEntity;
import com.epam.training.infrastructure.persistence.entity.TrainingTypeEntity;
import com.epam.training.infrastructure.persistence.entity.UserEntity;
import com.epam.training.infrastructure.persistence.mapper.TrainingMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Expression;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Repository("jpaTrainingDao")
@Transactional
public class JpaTrainingDao implements TrainingDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Training create(Training training) {

        TraineeEntity trainee = findRequired(TraineeEntity.class, training.getTraineeId());

        TrainerEntity trainer = findRequired(TrainerEntity.class, training.getTrainerId());

        TrainingTypeEntity trainingType = findRequired(TrainingTypeEntity.class, training.getTrainingType().getTrainingTypeId());

        TrainingEntity entity = TrainingMapper.toEntity(
                training,
                trainee,
                trainer,
                trainingType
        );

        entityManager.persist(entity);

        return TrainingMapper.toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> select(Long id) {
        return Optional.ofNullable(entityManager.find(TrainingEntity.class, id)).map(TrainingMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingSummary> findByTraineeUsername(String username, TraineeTrainingCriteria criteria) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<TrainingSummary> query = cb.createQuery(TrainingSummary.class);

        Root<TrainingEntity> root = query.from(TrainingEntity.class);

        Join<TrainingEntity, TraineeEntity> trainee = root.join("trainee");

        Join<TraineeEntity, UserEntity> traineeUser = trainee.join("user");

        Join<TrainingEntity, TrainerEntity> trainer = root.join("trainer");

        Join<TrainerEntity, UserEntity> trainerUser = trainer.join("user");

        Join<TrainingEntity, TrainingTypeEntity> trainingType = root.join("trainingType");

        List<Predicate> predicates = new ArrayList<>();

        predicates.add(cb.equal(traineeUser.get("userName"), username));

        addDatePredicates(cb, root, predicates, criteria.fromDate(), criteria.toDate());

        if (criteria.trainerName() != null) {
            predicates.add(buildNamePredicate(cb, trainerUser, criteria.trainerName()));
        }

        if (criteria.trainingTypeId() != null) {
            predicates.add(cb.equal(trainingType.get("trainingTypeId"), criteria.trainingTypeId()));
        }

        log.debug("Searching trainee trainings");

        return executeTrainingQuery(
                cb,
                query,
                root,
                predicates,
                trainerUser,
                traineeUser,
                trainingType
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingSummary> findByTrainerUsername(String username, TrainerTrainingCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<TrainingSummary> query = cb.createQuery(TrainingSummary.class);

        Root<TrainingEntity> root = query.from(TrainingEntity.class);

        Join<TrainingEntity, TrainerEntity> trainer = root.join("trainer");

        Join<TrainerEntity, UserEntity> trainerUser = trainer.join("user");

        Join<TrainingEntity, TraineeEntity> trainee = root.join("trainee");

        Join<TraineeEntity, UserEntity> traineeUser = trainee.join("user");

        Join<TrainingEntity, TrainingTypeEntity> trainingType = root.join("trainingType");

        List<Predicate> predicates = new ArrayList<>();

        predicates.add(cb.equal(trainerUser.get("userName"), username));

        addDatePredicates(cb, root, predicates, criteria.fromDate(), criteria.toDate());

        if (criteria.traineeName() != null) {
            predicates.add(buildNamePredicate(cb, traineeUser, criteria.traineeName()));
        }

        log.debug("Searching trainer trainings");

        return executeTrainingQuery(
                cb,
                query,
                root,
                predicates,
                trainerUser,
                traineeUser,
                trainingType
        );
    }

    private <T> T findRequired(Class<T> entityClass, Long id) {

        T entity = entityManager.find(entityClass, id);

        if (entity == null) {
            log.warn("{} not found. ID: {}", entityClass.getSimpleName(), id);
            throw new ResourceNotFoundException("Referenced resource not found. ID: " + id);
        }

        return entity;
    }

    private void addDatePredicates(CriteriaBuilder cb, Root<TrainingEntity> root, List<Predicate> predicates, LocalDate fromDate, LocalDate toDate) {

        if (fromDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("trainingDate"), fromDate));
        }

        if (toDate != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("trainingDate"), toDate));
        }
    }

    private Expression<String> buildFullName(CriteriaBuilder cb, Join<?, UserEntity> user) {
        return cb.concat(cb.concat(user.<String>get("firstName"), " "), user.<String>get("lastName"));
    }

    private Predicate buildNamePredicate(CriteriaBuilder cb, Join<?, UserEntity> user, String name) {
        Expression<String> fullName = buildFullName(cb, user);

        String pattern = "%" + name
                .strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
                + "%";

        return cb.like(cb.lower(fullName), pattern, '\\');
    }

    private List<TrainingSummary> executeTrainingQuery(CriteriaBuilder cb,
            CriteriaQuery<TrainingSummary> query,
            Root<TrainingEntity> root,
            List<Predicate> predicates,
            Join<TrainerEntity, UserEntity> trainerUser,
            Join<TraineeEntity, UserEntity> traineeUser,
            Join<TrainingEntity, TrainingTypeEntity> trainingType) {

        query.select(cb.construct(TrainingSummary.class, root.get("trainingName"), root.get("trainingDate"),                 trainingType.get("trainingTypeName"),
                        root.get("trainingDuration"),
                        buildFullName(cb, trainerUser),
                        buildFullName(cb, traineeUser)
                )
        );

        query.where(predicates.toArray(Predicate[]::new));

        query.orderBy(cb.desc(root.get("trainingDate")), cb.desc(root.get("trainingId")));

        List<TrainingSummary> result = entityManager.createQuery(query).getResultList();

        log.debug("Training search completed. Results: {}", result.size());

        return result;
    }
}