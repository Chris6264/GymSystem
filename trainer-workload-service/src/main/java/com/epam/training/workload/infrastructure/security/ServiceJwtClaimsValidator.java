package com.epam.training.workload.infrastructure.security;

import com.epam.training.workload.infrastructure.config.WorkloadJwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class ServiceJwtClaimsValidator implements OAuth2TokenValidator<Jwt> {

    private static final String EXPECTED_SUBJECT = "gym-system";
    private static final String EXPECTED_TOKEN_USE = "service";
    private static final Duration MAXIMUM_TOKEN_TTL = Duration.ofMinutes(5);
    private final WorkloadJwtProperties properties;
    private final Clock clock;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (!properties.issuer().equals(jwt.getClaimAsString("iss"))) return invalid("Invalid token issuer");

        if (!List.of(properties.audience()).equals(jwt.getAudience())) return invalid("Invalid token audience");

        if (!EXPECTED_SUBJECT.equals(jwt.getSubject())) return invalid("Invalid token subject");

        if (!EXPECTED_TOKEN_USE.equals(jwt.getClaims().get("token_use"))) return invalid("Invalid token use");

        if (jwt.getId() == null || jwt.getId().isBlank()) return invalid("Missing token identifier");

        Instant issuedAt = jwt.getIssuedAt();
        Instant expiresAt = jwt.getExpiresAt();
        Instant now = clock.instant();

        if (issuedAt == null || expiresAt == null) return invalid("Missing required timestamps");

        if (issuedAt.isAfter(now)) return invalid("Token issued in the future");

        if (!expiresAt.isAfter(now) || !expiresAt.isAfter(issuedAt)) return invalid("Invalid token expiration");

        if (Duration.between(issuedAt, expiresAt).compareTo(MAXIMUM_TOKEN_TTL) > 0) return invalid("Token lifetime exceeds the maximum");

        Object scope = jwt.getClaims().get("scope");

        if (scope != null && !(scope instanceof String)) return invalid("Invalid scope format");

        return OAuth2TokenValidatorResult.success();
    }

    private OAuth2TokenValidatorResult invalid(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", description, null));
    }
}