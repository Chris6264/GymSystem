package com.epam.training.workload.infrastructure.config;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WorkloadJwtConfigTest {

    private static KeyPair validKeys;
    private static KeyPair weakKeys;

    private final WorkloadJwtConfig config = new WorkloadJwtConfig();

    @BeforeAll
    static void generateKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        validKeys = generator.generateKeyPair();

        generator.initialize(1024);
        weakKeys = generator.generateKeyPair();
    }

    private ByteArrayResource publicKey(KeyPair keys) {
        String encoded = Base64.getMimeEncoder(64, new byte[]{'\n'})
                .encodeToString(keys.getPublic().getEncoded());

        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + encoded + "\n"
                + "-----END PUBLIC KEY-----\n";

        return new ByteArrayResource(pem.getBytes(StandardCharsets.UTF_8));
    }

    private WorkloadJwtProperties properties(ByteArrayResource resource) {
        return new WorkloadJwtProperties(
                "gym-system-internal",
                "trainer-workload-service",
                resource
        );
    }

    @Test
    void shouldConfigureDecoderWithValidPublicKey() {
        var decoder = config.jwtDecoder(properties(publicKey(validKeys)));

        var encoder = NimbusJwtEncoder.withKeyPair(
                (RSAPublicKey) validKeys.getPublic(),
                (RSAPrivateKey) validKeys.getPrivate()
        ).algorithm(SignatureAlgorithm.RS256).build();

        Instant now = Instant.now();

        var claims = JwtClaimsSet.builder()
                .issuer("gym-system-internal")
                .subject("gym-system")
                .audience(List.of("trainer-workload-service"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .id("test-token")
                .claim("token_use", "service")
                .claim("scope", "workload.write")
                .build();

        var header = JwsHeader.with(SignatureAlgorithm.RS256)
                .type("JWT").build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        var jwt = decoder.decode(token);

        assertEquals("gym-system", jwt.getSubject());
        assertEquals("workload.write", jwt.getClaimAsString("scope"));
    }

    @Test
    void shouldRejectWeakPublicKey() {
        assertThrows(IllegalArgumentException.class,
                () -> config.jwtDecoder(properties(publicKey(weakKeys))));
    }

    @Test
    void shouldRejectMalformedPublicKey() {
        var invalid = new ByteArrayResource(
                "invalid-public-key".getBytes(StandardCharsets.UTF_8));

        assertThrows(IllegalStateException.class,
                () -> config.jwtDecoder(properties(invalid)));
    }

    @Test
    void shouldRejectMissingPublicKeyFile() {
        var properties = new WorkloadJwtProperties(
                "gym-system-internal",
                "trainer-workload-service",
                new FileSystemResource("nonexistent-test-public-key.pem")
        );

        assertThrows(IllegalStateException.class,
                () -> config.jwtDecoder(properties));
    }
}