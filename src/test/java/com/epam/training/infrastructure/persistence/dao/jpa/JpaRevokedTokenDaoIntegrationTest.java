package com.epam.training.infrastructure.persistence.dao.jpa;

import com.epam.training.application.port.out.RevokedTokenDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class JpaRevokedTokenDaoIntegrationTest extends AbstractJpaIntegrationTest {

    private RevokedTokenDao tokens() {
        return context.getBean(RevokedTokenDao.class);
    }

    private long countByTokenId(String tokenId) {
        return jdbcTemplate.queryForObject("""
                SELECT count(*)
                FROM public.revoked_tokens
                WHERE token_id = ?
                """, Long.class, tokenId);
    }

    @Test
    void shouldReturnFalseForUnknownToken() {
        assertFalse(tokens().existsByTokenId(UUID.randomUUID().toString()));
    }

    @Test
    void shouldPersistRevokedToken() {
        String tokenId = UUID.randomUUID().toString();
        Instant expiresAt = Instant.parse("2030-01-01T12:00:00Z");

        tokens().revoke(tokenId, expiresAt);

        assertTrue(tokens().existsByTokenId(tokenId));
        assertEquals(1L, countByTokenId(tokenId));

        var stored = jdbcTemplate.queryForObject("""
                SELECT expires_at
                FROM public.revoked_tokens
                WHERE token_id = ?
                """, OffsetDateTime.class, tokenId);

        assertNotNull(stored);
        assertEquals(expiresAt, stored.toInstant());
    }

    @Test
    void shouldRevokeTokenIdempotently() {
        String tokenId = UUID.randomUUID().toString();
        Instant expiresAt = Instant.parse("2030-01-01T12:00:00Z");

        tokens().revoke(tokenId, expiresAt);
        tokens().revoke(tokenId, expiresAt);

        assertTrue(tokens().existsByTokenId(tokenId));
        assertEquals(1L, countByTokenId(tokenId));
    }

    @Test
    void shouldDeleteOnlyTokensExpiredBeforeThreshold() {
        Instant threshold = Instant.parse("2030-01-01T12:00:00Z");

        String expired = UUID.randomUUID().toString();
        String boundary = UUID.randomUUID().toString();
        String valid = UUID.randomUUID().toString();

        tokens().revoke(expired, threshold.minusSeconds(1));
        tokens().revoke(boundary, threshold);
        tokens().revoke(valid, threshold.plusSeconds(60));

        int deleted = tokens().deleteExpiredBefore(threshold);

        assertEquals(1, deleted);
        assertFalse(tokens().existsByTokenId(expired));
        assertTrue(tokens().existsByTokenId(boundary));
        assertTrue(tokens().existsByTokenId(valid));
    }

    @Test
    void shouldHandleConcurrentRevocationsWithoutDuplicates() throws Exception {
        String tokenId = UUID.randomUUID().toString();
        Instant expiresAt = Instant.parse("2030-01-01T12:00:00Z");

        var startSignal = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {

            var first = executor.submit(() -> {
                startSignal.await();

                tokens().revoke(tokenId, expiresAt);

                return null;
            });

            var second = executor.submit(() -> {
                startSignal.await();

                tokens().revoke(tokenId, expiresAt);

                return null;
            });

            startSignal.countDown();

            first.get(30, TimeUnit.SECONDS);
            second.get(30, TimeUnit.SECONDS);
        }

        assertTrue(tokens().existsByTokenId(tokenId));
        assertEquals(1L, countByTokenId(tokenId));
    }
}