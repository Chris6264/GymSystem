package com.epam.training.workload.infrastructure.security;

import com.epam.training.workload.infrastructure.config.WorkloadJwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceJwtClaimsValidatorTest {

    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");

    private final WorkloadJwtProperties properties = new WorkloadJwtProperties(
            "gym-system-internal",
            "trainer-workload-service",
            new ByteArrayResource(new byte[0])
    );

    private final ServiceJwtClaimsValidator validator =
            new ServiceJwtClaimsValidator(
                    properties, Clock.fixed(NOW, ZoneOffset.UTC));

    private Jwt.Builder validClaims() {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .issuer("gym-system-internal")
                .subject("gym-system")
                .audience(List.of("trainer-workload-service"))
                .issuedAt(NOW)
                .expiresAt(NOW.plusSeconds(60))
                .jti("test-token-id")
                .claim("token_use", "service")
                .claim("scope", "workload.write");
    }

    @Test
    void shouldAcceptValidToken() {
        assertFalse(validator.validate(validClaims().build()).hasErrors());
    }

    @Test
    void shouldAcceptMaximumAllowedLifetime() {
        var jwt = validClaims()
                .expiresAt(NOW.plus(Duration.ofMinutes(5)))
                .build();

        assertFalse(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectLifetimeAboveMaximum() {
        var jwt = validClaims()
                .expiresAt(NOW.plusSeconds(301))
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectTokenExactlyAtExpirationTime() {
        var jwt = validClaims()
                .issuedAt(NOW.minusSeconds(60))
                .expiresAt(NOW)
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectTokenIssuedInFuture() {
        var jwt = validClaims()
                .issuedAt(NOW.plusSeconds(1))
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectMissingIssuedAtClaim() {
        var jwt = validClaims()
                .claims(claims -> claims.remove("iat"))
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectMissingExpirationClaim() {
        var jwt = validClaims()
                .claims(claims -> claims.remove("exp"))
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldAcceptAuthenticationWithoutScope() {
        var jwt = validClaims()
                .claims(claims -> claims.remove("scope"))
                .build();

        assertFalse(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectNonStringScope() {
        var jwt = validClaims()
                .claim("scope", 123)
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }

    @Test
    void shouldRejectAdditionalUntrustedAudience() {
        var jwt = validClaims()
                .audience(List.of("trainer-workload-service", "other-service"))
                .build();

        assertTrue(validator.validate(jwt).hasErrors());
    }
}