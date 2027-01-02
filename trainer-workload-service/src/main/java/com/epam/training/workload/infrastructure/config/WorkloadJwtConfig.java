package com.epam.training.workload.infrastructure.config;

import com.epam.training.workload.infrastructure.security.ServiceJwtClaimsValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.MappedJwtClaimSetConverter;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;

@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(WorkloadJwtProperties.class)
public class WorkloadJwtConfig {

    private static final int MINIMUM_KEY_SIZE = 2048;

    @Bean
    public JwtDecoder jwtDecoder(WorkloadJwtProperties properties) {
        RSAPublicKey publicKey;

        try (InputStream stream = properties.publicKey().getInputStream()) {
            publicKey = RsaKeyConverters.x509().convert(stream);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Unable to load service JWT public key", exception);
        }

        if (publicKey == null) throw new IllegalStateException("Service JWT public key is invalid");

        if (publicKey.getModulus().bitLength() < MINIMUM_KEY_SIZE)
            throw new IllegalArgumentException("Service JWT RSA key must contain at least 2048 bits");

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();

        MappedJwtClaimSetConverter claimSetConverter = MappedJwtClaimSetConverter.withDefaults(Map.of());

        decoder.setClaimSetConverter(claims -> {
            if (claims.get(JwtClaimNames.IAT) == null || claims.get(JwtClaimNames.EXP) == null) throw new BadJwtException("Missing required JWT timestamps");

            return claimSetConverter.convert(claims);
        });

        JwtTimestampValidator timestampValidator = new JwtTimestampValidator(Duration.ZERO);

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestampValidator, new ServiceJwtClaimsValidator(properties, Clock.systemUTC())));

        log.info("Service JWT decoder configured. Issuer: {}, audience: {}", properties.issuer(), properties.audience());

        return decoder;
    }
}