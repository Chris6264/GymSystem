package com.epam.training.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "revoked_tokens", indexes = {@Index(name = "idx_revoked_tokens_expires_at", columnList = "expires_at")})
public class RevokedTokenEntity {

    @Id
    @Column(name = "token_id", length = 255, nullable = false, updatable = false)
    private String tokenId;

    @Column(name = "expires_at", nullable = false, updatable = false, columnDefinition = "timestamp with time zone")
    private Instant expiresAt;
}