package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.LoginAttemptDao;
import com.epam.training.domain.model.LoginAttempt;
import com.epam.training.infrastructure.persistence.entity.LoginAttemptEntity;
import com.epam.training.infrastructure.persistence.entity.UserEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class JpaLoginAttemptDao implements LoginAttemptDao {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Long> lockUserByUsername(String username) {
        return entityManager.createQuery("""
                        SELECT u FROM UserEntity u
                        WHERE u.userName = :username
                        """, UserEntity.class)
                .setParameter("username", username)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList()
                .stream()
                .findFirst()
                .map(UserEntity::getUserId);
    }

    @Override
    public Optional<LoginAttempt> findByUserId(Long userId) {
        return Optional.ofNullable(entityManager.find(LoginAttemptEntity.class, userId)).map(entity -> new LoginAttempt(entity.getUserId(), entity.getFailedAttempts(), entity.getLockedUntil()));
    }

    @Override
    public void save(LoginAttempt loginAttempt) {
        LoginAttemptEntity entity = entityManager.find(LoginAttemptEntity.class, loginAttempt.userId());

        if (entity == null) {
            UserEntity user = entityManager.getReference(UserEntity.class, loginAttempt.userId());

            entityManager.persist(new LoginAttemptEntity(user, loginAttempt.failedAttempts(), loginAttempt.lockedUntil()));

            return;
        }

        entity.setFailedAttempts(loginAttempt.failedAttempts());
        entity.setLockedUntil(loginAttempt.lockedUntil());
    }

    @Override
    public void deleteByUserId(Long userId) {
        LoginAttemptEntity entity = entityManager.find(LoginAttemptEntity.class, userId);

        if (entity != null) entityManager.remove(entity);
    }
}