package com.epam.training.infrastructure.config;

import com.epam.training.application.security.WorkloadScope;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class ServiceJwtConfigTest {

    private static KeyPair validKeys;
    private static KeyPair differentKeys;
    private static KeyPair weakKeys;

    private final ServiceJwtConfig config = new ServiceJwtConfig();

    private final ServiceJwtProperties properties =
            new ServiceJwtProperties(
                    "gym-system-internal",
                    "trainer-workload-service",
                    Duration.ofSeconds(60)
            );

    @BeforeAll
    static void generateKeys() throws Exception {
        validKeys = generateKeyPair(2048);
        differentKeys = generateKeyPair(2048);
        weakKeys = generateKeyPair(1024);
    }

    private static KeyPair generateKeyPair(int size) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(size);

        return generator.generateKeyPair();
    }

    private ByteArrayResource pem(String type, byte[] encoded) {
        String base64 = Base64.getMimeEncoder(
                64, new byte[]{'\n'}).encodeToString(encoded);

        String content = "-----BEGIN " + type + "-----\n"
                + base64 + "\n"
                + "-----END " + type + "-----\n";

        return new ByteArrayResource(
                content.getBytes(StandardCharsets.UTF_8));
    }

    private ServiceJwtKeyProperties keyProperties(
            KeyPair privatePair, KeyPair publicPair
    ) {
        return new ServiceJwtKeyProperties(
                pem("PRIVATE KEY", privatePair.getPrivate().getEncoded()),
                pem("PUBLIC KEY", publicPair.getPublic().getEncoded())
        );
    }

    @Test
    void shouldConfigureIssuerUsingValidRsaKeys() {
        var issuer = config.workloadTokenIssuer(
                properties, keyProperties(validKeys, validKeys));

        var decoder = NimbusJwtDecoder.withPublicKey(
                (RSAPublicKey) validKeys.getPublic()).build();

        var jwt = decoder.decode(issuer.issue(WorkloadScope.WRITE));

        assertEquals("gym-system", jwt.getSubject());
        assertEquals("service", jwt.getClaimAsString("token_use"));
        assertEquals("workload.write", jwt.getClaimAsString("scope"));
    }

    @Test
    void shouldRejectWeakRsaKeys() {
        assertThrows(IllegalArgumentException.class, () ->
                config.workloadTokenIssuer(
                        properties, keyProperties(weakKeys, weakKeys)));
    }

    @Test
    void shouldRejectMismatchedKeys() {
        assertThrows(IllegalArgumentException.class, () ->
                config.workloadTokenIssuer(
                        properties, keyProperties(validKeys, differentKeys)));
    }

    @Test
    void shouldRejectInvalidPrivateKey() {
        var invalid = new ByteArrayResource(
                "invalid-private-key".getBytes(StandardCharsets.UTF_8));

        var keys = new ServiceJwtKeyProperties(
                invalid,
                pem("PUBLIC KEY", validKeys.getPublic().getEncoded())
        );

        assertThrows(IllegalStateException.class, () ->
                config.workloadTokenIssuer(properties, keys));
    }

    @Test
    void shouldRejectInvalidPublicKey() {
        var invalid = new ByteArrayResource(
                "invalid-public-key".getBytes(StandardCharsets.UTF_8));

        var keys = new ServiceJwtKeyProperties(
                pem("PRIVATE KEY", validKeys.getPrivate().getEncoded()),
                invalid
        );

        assertThrows(IllegalStateException.class, () ->
                config.workloadTokenIssuer(properties, keys));
    }

    @Test
    void shouldRejectMissingPrivateKeyProperty() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtKeyProperties(
                        null,
                        pem("PUBLIC KEY", validKeys.getPublic().getEncoded())
                ));
    }

    @Test
    void shouldRejectMissingPublicKeyProperty() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServiceJwtKeyProperties(
                        pem("PRIVATE KEY", validKeys.getPrivate().getEncoded()),
                        null
                ));
    }
}