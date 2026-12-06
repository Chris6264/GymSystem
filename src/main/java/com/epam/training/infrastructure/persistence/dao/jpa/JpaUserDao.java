package com.epam.training.infrastructure.persistence.dao.jpa;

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
        """,Long.class)
                .setParameter("username",username)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    public boolean existsByUsernameAndUserIdNot(String username, Long userId) {
        return !entityManager.createQuery("""
            SELECT u.userId
            FROM UserEntity u
            WHERE u.userName = :username
            AND u.userId <> :userId
            """, Long.class)
                .setParameter("username", username)
                .setParameter("userId", userId)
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
                .setParameter("username",username)
                .getResultList()
                .stream()
                .findFirst()
                .map(this::toCredentials);
    }

    @Override
    public void updatePassword(Long userId, String encodedPassword) {
        UserEntity  user = entityManager.find(UserEntity.class,userId);

        if(user == null){
            log.warn("Cannot update password. User ID: {} not found", userId);
            throw new IllegalArgumentException("User not found");
        }

        user.setPassword(encodedPassword);

        log.debug("Password updated in persistence context. User ID: {}", userId);
    }

    @Override
    public boolean updateActiveStatus(Long userId, boolean active) {
            int updatedRows = entityManager.createQuery("""
            UPDATE UserEntity u
            SET u.active = :active
            WHERE u.userId = :userId
            AND u.active <> :active
            """)
                    .setParameter("active",active)
                    .setParameter("userId",userId)
                    .executeUpdate();

            return updatedRows == 1;
    }

    private UserCredentials toCredentials(UserEntity entity){
        return new UserCredentials(entity.getUserId(),
                entity.getUserName(),
                entity.getPassword(),
                entity.isActive());
    }
}
