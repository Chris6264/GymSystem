package com.epam.training.infrastructure.security;

import com.epam.training.application.security.WorkloadScope;
import com.epam.training.infrastructure.config.ServiceJwtProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.*;

class JwtWorkloadTokenIssuerTest {

    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");

    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static final ServiceJwtProperties PROPERTIES =
            new ServiceJwtProperties(
                    "gym-system-internal",
                    "trainer-workload-service",
                    Duration.ofSeconds(60)
            );

    private static KeyPair keyPair;

    private JwtWorkloadTokenIssuer issuer;
    private NimbusJwtDecoder decoder;

    @BeforeAll
    static void generateKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        keyPair = generator.generateKeyPair();
    }

    @BeforeEach
    void setUp() {
        var encoder = NimbusJwtEncoder.withKeyPair(
                        (RSAPublicKey) keyPair.getPublic(),
                        (RSAPrivateKey) keyPair.getPrivate()
                )
                .algorithm(SignatureAlgorithm.RS256)
                .build();

        decoder = NimbusJwtDecoder
                .withPublicKey((RSAPublicKey) keyPair.getPublic())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        var validator = new JwtTimestampValidator(Duration.ZERO);
        validator.setClock(CLOCK);

        decoder.setJwtValidator(validator);

        issuer = new JwtWorkloadTokenIssuer(encoder, PROPERTIES, CLOCK);
    }

    @Test
    void shouldIssueSignedServiceToken() {
        var token = issuer.issue(WorkloadScope.WRITE);
        var jwt = decoder.decode(token);

        assertEquals("RS256", jwt.getHeaders().get("alg"));
        assertEquals("JWT", jwt.getHeaders().get("typ"));
        assertEquals(PROPERTIES.issuer(), jwt.getClaimAsString("iss"));
        assertEquals("gym-system", jwt.getSubject());
        assertEquals(List.of(PROPERTIES.audience()), jwt.getAudience());
        assertEquals("service", jwt.getClaimAsString("token_use"));
        assertEquals(NOW, jwt.getIssuedAt());
        assertEquals(NOW.plusSeconds(60), jwt.getExpiresAt());
        assertNotNull(jwt.getId());
        assertFalse(jwt.getId().isBlank());
    }

    @ParameterizedTest
    @EnumSource(WorkloadScope.class)
    void shouldGrantOnlyRequestedScope(WorkloadScope scope) {
        var token = issuer.issue(scope);
        var jwt = decoder.decode(token);

        assertEquals(scope.getValue(), jwt.getClaimAsString("scope"));
    }

    @Test
    void shouldGenerateUniqueTokenIdentifiers() {
        var first = decoder.decode(issuer.issue(WorkloadScope.WRITE));
        var second = decoder.decode(issuer.issue(WorkloadScope.WRITE));

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void shouldNotIncludeUserAuthenticationClaims() {
        var jwt = decoder.decode(issuer.issue(WorkloadScope.READ));

        assertFalse(jwt.getClaims().containsKey("username"));
        assertFalse(jwt.getClaims().containsKey("password"));
        assertFalse(jwt.getClaims().containsKey("role"));
        assertFalse(jwt.getClaims().containsKey("ver"));
    }

    @Test
    void shouldRejectNullScope() {
        assertThrows(NullPointerException.class, () -> issuer.issue(null));
    }

    @Test
    void shouldRejectTokenVerifiedWithDifferentPublicKey() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        var differentKey = generator.generateKeyPair();

        var differentDecoder = NimbusJwtDecoder
                .withPublicKey((RSAPublicKey) differentKey.getPublic())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        var token = issuer.issue(WorkloadScope.WRITE);

        assertThrows(JwtException.class, () -> differentDecoder.decode(token));
    }

    @Test
    void shouldLogTokenIssuanceWithoutExposingToken() {
        Logger logger = (Logger) LoggerFactory.getLogger(JwtWorkloadTokenIssuer.class);
        Level previousLevel = logger.getLevel();

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();

        logger.addAppender(appender);
        logger.setLevel(Level.DEBUG);

        try {
            String token = issuer.issue(WorkloadScope.WRITE);

            var messages = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .toList();

            assertTrue(messages.stream().anyMatch(message ->
                    message.contains("Service access token issued")));

            assertTrue(messages.stream().anyMatch(message ->
                    message.contains("workload.write")));

            assertTrue(messages.stream().anyMatch(message ->
                    message.contains("trainer-workload-service")));

            assertFalse(messages.stream().anyMatch(message ->
                    message.contains(token)));

        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
    }
}