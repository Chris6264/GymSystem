package com.epam.training.infrastructure.security;

import com.epam.training.application.port.out.WorkloadTokenIssuer;
import com.epam.training.application.security.WorkloadScope;
import com.epam.training.infrastructure.config.ServiceJwtProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class JwtWorkloadTokenIssuer implements WorkloadTokenIssuer {
    private static final String SUBJECT = "gym-system";
    private static final String TOKEN_USE = "service";

    private final JwtEncoder jwtEncoder;
    private final ServiceJwtProperties properties;
    private final Clock clock;

    @Override
    public String issue(WorkloadScope scope) {
        Objects.requireNonNull(scope, "Workload scope is required");

        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = now.plus(properties.accessTokenTtl());

        var claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(SUBJECT)
                .audience(List.of(properties.audience()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("token_use", TOKEN_USE)
                .claim("scope", scope.getValue())
                .build();

        var header = JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        log.debug("Service access token issued. Audience: {}, scope: {}", properties.audience(), scope.getValue());

        return token;
    }
}