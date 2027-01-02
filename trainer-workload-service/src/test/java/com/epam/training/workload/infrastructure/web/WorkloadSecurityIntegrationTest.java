package com.epam.training.workload.infrastructure.web;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:workload_security_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkloadSecurityIntegrationTest {

    private static final String UPDATE_PATH = "/api/workloads";
    private static final String QUERY_PATH = "/api/trainers/Jane.Smith/workload";

    private static final String REQUEST = """
            {
                "trainerUsername": "Jane.Smith",
                "trainerFirstName": "Jane",
                "trainerLastName": "Smith",
                "isActive": true,
                "trainingDate": "2026-12-15",
                "trainingDuration": 60,
                "actionType": "ADD"
            }
            """;

    private static JwtEncoder encoder;
    private static JwtEncoder differentEncoder;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeAll
    static void configureEncoders() throws Exception {
        RSAPrivateKey privateKey;
        RSAPublicKey publicKey;

        try (var privateStream = Files.newInputStream(
                Path.of("../.keys/test/private.pem"));
             var publicStream = Files.newInputStream(
                     Path.of("../.keys/test/public.pem"))) {

            privateKey = RsaKeyConverters.pkcs8().convert(privateStream);
            publicKey = RsaKeyConverters.x509().convert(publicStream);
        }

        encoder = NimbusJwtEncoder.withKeyPair(publicKey, privateKey)
                .algorithm(SignatureAlgorithm.RS256)
                .build();

        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        var differentKeys = generator.generateKeyPair();

        differentEncoder = NimbusJwtEncoder.withKeyPair(
                        (RSAPublicKey) differentKeys.getPublic(),
                        (RSAPrivateKey) differentKeys.getPrivate())
                .algorithm(SignatureAlgorithm.RS256)
                .build();
    }

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.update("DELETE FROM monthly_workloads");
        jdbcTemplate.update("DELETE FROM trainer_workloads");
    }

    private JwtClaimsSet.Builder claims(String scope) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        return JwtClaimsSet.builder()
                .issuer("gym-system-internal")
                .subject("gym-system")
                .audience(List.of("trainer-workload-service"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .id(UUID.randomUUID().toString())
                .claim("token_use", "service")
                .claim("scope", scope);
    }

    private String encode(JwtEncoder signer, JwtClaimsSet claims) {
        var header = JwsHeader.with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        return signer.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    private String token(String scope) {
        return encode(encoder, claims(scope).build());
    }

    private String token(String scope, Consumer<JwtClaimsSet.Builder> customizer) {
        var builder = claims(scope);
        customizer.accept(builder);

        return encode(encoder, builder.build());
    }

    private void update(String token, int expectedStatus) throws Exception {
        mockMvc.perform(post(UPDATE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().is(expectedStatus));
    }

    private void assertEmptyDatabase() {
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM monthly_workloads", Long.class));
    }

    @Test
    void shouldExposeHealthWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldRejectWorkloadUpdateWithoutToken() throws Exception {
        mockMvc.perform(post(UPDATE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")));

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectWorkloadQueryWithoutToken() throws Exception {
        mockMvc.perform(get(QUERY_PATH)
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowWorkloadUpdateWithWriteScope() throws Exception {
        update(token("workload.write"), 200);

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));
    }

    @Test
    void shouldAllowWorkloadQueryWithReadScope() throws Exception {
        update(token("workload.write"), 200);

        mockMvc.perform(get(QUERY_PATH)
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token("workload.read"))
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainingSummaryDuration").value(60));
    }

    @Test
    void shouldRejectWorkloadUpdateWithReadScope() throws Exception {
        update(token("workload.read"), 403);

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectWorkloadQueryWithWriteScope() throws Exception {
        mockMvc.perform(get(QUERY_PATH)
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token("workload.write"))
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectTokenWithoutScope() throws Exception {
        String token = token("workload.write",
                builder -> builder.claims(map -> map.remove("scope")));

        update(token, 403);

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectUnknownScope() throws Exception {
        update(token("workload.admin"), 403);

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectMalformedToken() throws Exception {
        update("invalid-token", 401);

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectTokenWithInvalidSignature() throws Exception {
        String token = encode(
                differentEncoder, claims("workload.write").build());

        update(token, 401);

        assertEmptyDatabase();
    }

    @Test
    void shouldRejectUserTokenSignedWithHs256() throws Exception {
        var secretKey = new SecretKeySpec(new byte[32], "HmacSHA256");

        var userEncoder = NimbusJwtEncoder.withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();

        var header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();

        var userClaims = claims("workload.write")
                .issuer("gym-system")
                .subject("1")
                .audience(List.of("gym-system-api"))
                .claim("token_use", "access")
                .claim("role", "TRAINER")
                .build();

        String userToken = userEncoder.encode(
                JwtEncoderParameters.from(header, userClaims)
        ).getTokenValue();

        update(userToken, 401);

        assertEmptyDatabase();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "issuer", "audience", "subject", "token_use", "jti",
            "expired", "future", "excessive_lifetime", "scope_type"
    })
    void shouldRejectTokenWithInvalidClaims(String invalidClaim) throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        String token = token("workload.write", builder -> {
            switch (invalidClaim) {
                case "issuer" -> builder.issuer("untrusted-issuer");
                case "audience" -> builder.audience(List.of("other-service"));
                case "subject" -> builder.subject("other-service");
                case "token_use" -> builder.claim("token_use", "access");
                case "jti" -> builder.id(" ");
                case "expired" -> builder
                        .issuedAt(now.minusSeconds(120))
                        .expiresAt(now.minusSeconds(60));
                case "future" -> builder
                        .issuedAt(now.plusSeconds(30))
                        .expiresAt(now.plusSeconds(90));
                case "excessive_lifetime" -> builder
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(600));
                case "scope_type" -> builder.claim("scope", 123);
                default -> throw new IllegalArgumentException(invalidClaim);
            }
        });

        update(token, 401);

        assertEmptyDatabase();
    }

    @ParameterizedTest
    @ValueSource(strings = {"iss", "aud", "sub", "iat", "exp", "jti", "token_use"})
    void shouldRejectTokenMissingRequiredClaim(String claim) throws Exception {
        String token = token("workload.write",
                builder -> builder.claims(map -> map.remove(claim)));

        update(token, 401);

        assertEmptyDatabase();
    }

    @Test
    void shouldDenyUnconfiguredEndpoints() throws Exception {
        mockMvc.perform(get("/api/unknown")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token("workload.read")))
                .andExpect(status().isForbidden());
    }
}