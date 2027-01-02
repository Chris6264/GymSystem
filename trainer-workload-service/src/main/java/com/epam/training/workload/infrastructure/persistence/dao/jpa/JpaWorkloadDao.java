package com.epam.training.workload.infrastructure.persistence.dao.jpa;

import com.epam.training.workload.application.port.out.WorkloadDao;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.infrastructure.persistence.entity.TrainerWorkloadEntity;
import com.epam.training.workload.infrastructure.persistence.mapper.WorkloadMapper;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.IntStream;

@Slf4j
@Repository
public class JpaWorkloadDao implements WorkloadDao {

    private static final int LOCK_COUNT = 64;
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;
    private final ReentrantLock[] locks;

    public JpaWorkloadDao(EntityManager entityManager, PlatformTransactionManager transactionManager) {
        this.entityManager = entityManager;
        this.transaction = new TransactionTemplate(transactionManager);
        this.locks = IntStream.range(0, LOCK_COUNT).mapToObj(index -> new ReentrantLock()).toArray(ReentrantLock[]::new);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TrainerWorkload> selectByUsername(String username) {
        return Optional.ofNullable(entityManager.find(TrainerWorkloadEntity.class,username)).map(WorkloadMapper::toDomain);
    }

    @Override
    public TrainerWorkload updateAtomically(String username, Function<Optional<TrainerWorkload>, TrainerWorkload> updater) {
        ReentrantLock lock = locks[Math.floorMod(username.hashCode(), LOCK_COUNT)];

        lock.lock();

        try {
            TrainerWorkload updated = Objects.requireNonNull(transaction.execute(status -> update(username,updater)));

            log.debug("Workload persistence transaction committed");

            return updated;
        } finally {
            lock.unlock();
        }
    }

    private TrainerWorkload update(String username, Function<Optional<TrainerWorkload>, TrainerWorkload> updater) {
        TrainerWorkloadEntity entity = entityManager.find(TrainerWorkloadEntity.class, username);

        Optional<TrainerWorkload> current = Optional.ofNullable(entity).map(WorkloadMapper::toDomain);

        TrainerWorkload updated = Objects.requireNonNull(updater.apply(current));

        if (!username.equals(updated.trainer().username())) throw new IllegalArgumentException("Trainer username does not match");

        if (entity == null) {
            entity = WorkloadMapper.toEntity(updated);
            entityManager.persist(entity);
        } else WorkloadMapper.updateEntity(updated, entity);

        entityManager.flush();

        return updated;
    }
}