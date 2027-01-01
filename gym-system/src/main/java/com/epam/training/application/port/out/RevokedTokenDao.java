package com.epam.training.application.port.out;

import java.time.Instant;

public interface RevokedTokenDao {
    void revoke(String tokenId, Instant expiresAt);

    boolean existsByTokenId(String tokenId);

    int deleteExpiredBefore(Instant threshold);
}