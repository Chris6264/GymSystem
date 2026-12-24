package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.RevokedTokenDao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Repository
@Transactional
public class JpaRevokedTokenDao implements RevokedTokenDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void revoke(String tokenId, Instant expiresAt) {
        entityManager.createNativeQuery("""
                INSERT INTO public.revoked_tokens (token_id, expires_at)
                VALUES (:tokenId, :expiresAt)
                ON CONFLICT (token_id) DO NOTHING
                """)
                .setParameter("tokenId", tokenId)
                .setParameter("expiresAt", expiresAt)
                .executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByTokenId(String tokenId) {
        return !entityManager.createQuery("""
                SELECT r.tokenId
                FROM RevokedTokenEntity r
                WHERE r.tokenId = :tokenId
                """, String.class)
                .setParameter("tokenId", tokenId)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    public int deleteExpiredBefore(Instant threshold) {
        return entityManager.createQuery("""
                DELETE FROM RevokedTokenEntity r
                WHERE r.expiresAt < :threshold
                """)
                .setParameter("threshold", threshold)
                .executeUpdate();
    }
}