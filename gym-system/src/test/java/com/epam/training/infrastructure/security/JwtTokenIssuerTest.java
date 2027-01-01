package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.domain.model.UserRole;
import com.epam.training.infrastructure.config.JwtConfig;
import com.epam.training.infrastructure.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenIssuerTest {

    private JwtTokenIssuer issuer;
    private JwtDecoder decoder;
    private JwtEncoder encoder;
    private JwtProperties properties;
    private JwtConfig config;

    private final AuthenticatedUser user = new AuthenticatedUser(1L, "Test.User", UserRole.TRAINER, true);

    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        config = new JwtConfig();

        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);

        properties = new JwtProperties("gym-system", "gym-system-api", Duration.ofMinutes(15), Base64.getEncoder().encodeToString(secret));

        var key = config.jwtSecretKey(properties);

        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key, properties);

        issuer = new JwtTokenIssuer(encoder, properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void shouldIssueValidAccessToken() {
        var result = issuer.issue(user);

        assertNotNull(result.token());
        assertEquals(900L, result.expiresIn());

        var jwt = decoder.decode(result.token());

        assertEquals("gym-system", jwt.getClaimAsString("iss"));
        assertEquals("1", jwt.getSubject());
        assertTrue(jwt.getAudience().contains("gym-system-api"));
        assertEquals("Test.User", jwt.getClaimAsString("username"));
        assertEquals("TRAINER", jwt.getClaimAsString("role"));
        assertEquals("access", jwt.getClaimAsString("token_use"));
        assertEquals(now, jwt.getIssuedAt());
        assertEquals(now.plusSeconds(900), jwt.getExpiresAt());
        assertNotNull(jwt.getId());
    }

    @Test
    void shouldGenerateUniqueTokenIdentifiers() {
        var first = decoder.decode(issuer.issue(user).token());
        var second = decoder.decode(issuer.issue(user).token());

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void shouldRejectNullUser() {
        assertThrows(AuthenticationException.class, () -> issuer.issue(null));
    }

    @Test
    void shouldRejectInactiveUser() {
        var inactive = new AuthenticatedUser(1L, user.username(), UserRole.TRAINER, false);

        assertThrows(AuthenticationException.class, () -> issuer.issue(inactive));
    }

    @Test
    void shouldRejectExpiredToken() {
        Clock expiredClock = Clock.fixed(now.minus(Duration.ofHours(1)), ZoneOffset.UTC);

        var expiredIssuer = new JwtTokenIssuer(encoder, properties, expiredClock);
        var token = expiredIssuer.issue(user).token();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectIncorrectIssuer() {
        var invalidProperties = new JwtProperties(
                "unknown-issuer",
                properties.audience(),
                properties.accessTokenTtl(),
                properties.secret()
        );

        var invalidIssuer = new JwtTokenIssuer(encoder, invalidProperties, Clock.fixed(now, ZoneOffset.UTC));

        assertThrows(JwtException.class, () -> decoder.decode(invalidIssuer.issue(user).token()));
    }

    @Test
    void shouldRejectIncorrectAudience() {
        var invalidProperties = new JwtProperties(
                properties.issuer(),
                "another-api",
                properties.accessTokenTtl(),
                properties.secret()
        );

        var invalidIssuer = new JwtTokenIssuer(encoder, invalidProperties, Clock.fixed(now, ZoneOffset.UTC));

        assertThrows(JwtException.class, () -> decoder.decode(invalidIssuer.issue(user).token()));
    }

    @Test
    void shouldRejectTokenSignedWithIncorrectSecret() {
        byte[] anotherSecret = new byte[32];
        new SecureRandom().nextBytes(anotherSecret);

        var invalidProperties = new JwtProperties(
                properties.issuer(),
                properties.audience(),
                properties.accessTokenTtl(),
                Base64.getEncoder().encodeToString(anotherSecret)
        );

        var wrongEncoder = config.jwtEncoder(config.jwtSecretKey(invalidProperties));
        var invalidIssuer = new JwtTokenIssuer(wrongEncoder, invalidProperties, Clock.fixed(now, ZoneOffset.UTC));

        assertThrows(JwtException.class, () -> decoder.decode(invalidIssuer.issue(user).token()));
    }

    @Test
    void shouldNotExposeTokenThroughToString() {
        var result = issuer.issue(user);

        assertFalse(result.toString().contains(result.token()));
        assertTrue(result.toString().contains("REDACTED"));
    }
}