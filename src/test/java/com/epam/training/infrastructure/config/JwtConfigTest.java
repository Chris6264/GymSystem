package com.epam.training.infrastructure.config;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.domain.model.UserRole;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private static final String ISSUER = "gym-system";
    private static final String AUDIENCE = "gym-system-api";
    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);

    private final JwtConfig config = new JwtConfig();

    private JwtProperties properties;
    private JwtEncoder encoder;
    private JwtDecoder decoder;

    private String secret(int size, byte value) {
        byte[] bytes = new byte[size];

        Arrays.fill(bytes, value);

        return Base64.getEncoder().encodeToString(bytes);
    }

    @BeforeEach
    void setUp() {
        properties = new JwtProperties(
                ISSUER, AUDIENCE, TOKEN_TTL, secret(32, (byte) 1));

        SecretKey key = config.jwtSecretKey(properties);

        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key, properties);
    }

    private JwtClaimsSet.Builder validClaims() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        return JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject("1")
                .audience(List.of(AUDIENCE))
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_TTL))
                .id("test-token-id")
                .claim("username", "John.Smith")
                .claim("role", "TRAINEE")
                .claim("token_use", "access")
                .claim("ver", 0L);
    }

    private String encode(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256)
                .type("JWT").build();

        return encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    void shouldCreateValidHmacSecretKey() {
        var key = config.jwtSecretKey(properties);

        assertEquals("HmacSHA256", key.getAlgorithm());
        assertEquals(32, key.getEncoded().length);
        assertArrayEquals(
                Base64.getDecoder().decode(properties.secret()),
                key.getEncoded()
        );
    }

    @Test
    void shouldAcceptSecretLargerThan256Bits() {
        var custom = new JwtProperties(
                ISSUER, AUDIENCE, TOKEN_TTL, secret(64, (byte) 2));

        assertEquals(64, config.jwtSecretKey(custom).getEncoded().length);
    }

    @Test
    void shouldRejectInvalidBase64Secret() {
        var invalid = new JwtProperties(
                ISSUER, AUDIENCE, TOKEN_TTL, "invalid-base64!!!");

        assertThrows(IllegalArgumentException.class,
                () -> config.jwtSecretKey(invalid));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 16, 31})
    void shouldRejectSecretsShorterThan256Bits(int size) {
        var invalid = new JwtProperties(
                ISSUER, AUDIENCE, TOKEN_TTL, secret(size, (byte) 1));

        assertThrows(IllegalArgumentException.class,
                () -> config.jwtSecretKey(invalid));
    }

    @Test
    void shouldDecodeValidAccessToken() {
        Jwt jwt = decoder.decode(encode(validClaims().build()));

        assertEquals(ISSUER, jwt.getClaimAsString("iss"));
        assertEquals(List.of(AUDIENCE), jwt.getAudience());
        assertEquals("1", jwt.getSubject());
        assertEquals("test-token-id", jwt.getId());
        assertEquals("access", jwt.getClaimAsString("token_use"));
        assertEquals(0L, ((Number) jwt.getClaims().get("ver")).longValue());
    }

    @Test
    void shouldRejectTokenWithIncorrectIssuer() {
        String token = encode(validClaims()
                .issuer("untrusted-issuer").build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenWithIncorrectAudience() {
        String token = encode(validClaims()
                .audience(List.of("untrusted-api")).build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {
        var otherProperties = new JwtProperties(
                ISSUER, AUDIENCE, TOKEN_TTL, secret(32, (byte) 2));

        var otherEncoder = config.jwtEncoder(
                config.jwtSecretKey(otherProperties));

        var header = JwsHeader.with(MacAlgorithm.HS256)
                .type("JWT").build();

        String token = otherEncoder.encode(
                JwtEncoderParameters.from(header, validClaims().build())
        ).getTokenValue();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectExpiredToken() {
        Instant now = Instant.now();

        String token = encode(validClaims()
                .issuedAt(now.minusSeconds(120))
                .expiresAt(now.minusSeconds(30))
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenBeforeNotBeforeTimestamp() {
        String token = encode(validClaims()
                .notBefore(Instant.now().plusSeconds(120))
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "iss", "aud", "sub", "iat", "exp", "jti", "token_use", "ver"
    })
    void shouldRejectTokenMissingRequiredClaim(String claim) throws Exception {
        String token = encode(validClaims()
                .claims(claims -> claims.remove(claim))
                .build());

        var rawClaims = SignedJWT.parse(token).getJWTClaimsSet().getClaims();

        assertFalse(rawClaims.containsKey(claim),
                "Encoded token must not contain claim: " + claim);

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }
    @Test
    void shouldRejectTokenWithBlankSubject() {
        String token = encode(validClaims().subject(" ").build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenWithBlankIdentifier() {
        String token = encode(validClaims().id(" ").build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenWithIncorrectTokenUse() {
        String token = encode(validClaims()
                .claim("token_use", "refresh")
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectNegativeTokenVersion() {
        String token = encode(validClaims()
                .claim("ver", -1L)
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectTokenVersionRepresentedAsString() {
        String token = encode(validClaims()
                .claim("ver", "0")
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldRejectDecimalTokenVersion() {
        String token = encode(validClaims()
                .claim("ver", 0.5)
                .build());

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void shouldIssueTokenUsingConfiguredIssuer() {
        var issuer = config.accessTokenIssuer(encoder, properties);

        var user = new AuthenticatedUser(
                1L, "John.Smith", UserRole.TRAINEE, true, 2L);

        var accessToken = issuer.issue(user);

        Jwt jwt = decoder.decode(accessToken.token());

        assertEquals(900L, accessToken.expiresIn());
        assertEquals(ISSUER, jwt.getClaimAsString("iss"));
        assertEquals(List.of(AUDIENCE), jwt.getAudience());
        assertEquals("John.Smith", jwt.getClaimAsString("username"));
        assertEquals(2L, ((Number) jwt.getClaims().get("ver")).longValue());
    }
}