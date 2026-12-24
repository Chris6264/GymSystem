package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.infrastructure.persistence.entity.UserEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j
@Repository
@Transactional
public class JpaUserDao implements UserDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return !entityManager.createQuery("""
                SELECT u.userId
                FROM UserEntity u
                WHERE u.userName = :username
                """, Long.class)
                .setParameter("username", username)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserCredentials> selectByUsername(String username) {
        return entityManager.createQuery("""
                SELECT u
                FROM UserEntity u
                WHERE u.userName = :username
                """, UserEntity.class)
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst()
                .map(this::toCredentials);
    }

    @Override
    public boolean updatePasswordIfCurrent(Long userId, long tokenVersion, String currentEncodedPassword, String newEncodedPassword) {
        int updatedRows = entityManager.createQuery("""
                UPDATE UserEntity u
                SET u.password = :newPassword,
                    u.tokenVersion = u.tokenVersion + 1
                WHERE u.userId = :userId
                AND u.password = :currentPassword
                AND u.tokenVersion = :tokenVersion
                AND u.active = true
                """)
                .setParameter("userId", userId)
                .setParameter("tokenVersion", tokenVersion)
                .setParameter("currentPassword", currentEncodedPassword)
                .setParameter("newPassword", newEncodedPassword)
                .executeUpdate();

        return updatedRows == 1;
    }

    @Override
    public boolean updateActiveStatus(Long userId, boolean active) {
        int updatedRows = entityManager.createQuery("""
                UPDATE UserEntity u
                SET u.active = :active,
                    u.tokenVersion = u.tokenVersion + 1
                WHERE u.userId = :userId
                AND u.active <> :active
                """)
                .setParameter("active", active)
                .setParameter("userId", userId)
                .executeUpdate();

        return updatedRows == 1;
    }

    @Override
    public boolean reactivateIfCurrent(Long userId, long tokenVersion) {
        int updatedRows = entityManager.createQuery("""
            UPDATE UserEntity u
            SET u.active = true,
                u.tokenVersion = u.tokenVersion + 1
            WHERE u.userId = :userId
            AND u.tokenVersion = :tokenVersion
            AND u.active = false
            """)
                .setParameter("userId", userId)
                .setParameter("tokenVersion", tokenVersion)
                .executeUpdate();

        return updatedRows == 1;
    }
    private UserCredentials toCredentials(UserEntity entity) {
        return new UserCredentials(
                entity.getUserId(),
                entity.getUserName(),
                entity.getPassword(),
                entity.isActive(),
                entity.getTokenVersion()
        );
    }
}