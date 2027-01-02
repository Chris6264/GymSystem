package com.epam.training.infrastructure.config;

import com.epam.training.application.port.out.WorkloadTokenIssuer;
import com.epam.training.infrastructure.security.JwtWorkloadTokenIssuer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;

@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ServiceJwtProperties.class, ServiceJwtKeyProperties.class})
public class ServiceJwtConfig {
    private static final int MINIMUM_KEY_SIZE = 2048;

    @Bean
    public WorkloadTokenIssuer workloadTokenIssuer(ServiceJwtProperties properties, ServiceJwtKeyProperties keyProperties) {
        RSAPrivateKey privateKey;
        RSAPublicKey publicKey;

        try (InputStream privateStream = keyProperties.privateKey().getInputStream();
             InputStream publicStream = keyProperties.publicKey().getInputStream()) {

            privateKey = RsaKeyConverters.pkcs8().convert(privateStream);
            publicKey = RsaKeyConverters.x509().convert(publicStream);

        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Unable to load service JWT RSA keys", exception);
        }

        if (privateKey == null || publicKey == null) throw new IllegalStateException("Service JWT RSA keys are invalid");

        if (publicKey.getModulus().bitLength() < MINIMUM_KEY_SIZE || privateKey.getModulus().bitLength() < MINIMUM_KEY_SIZE)
            throw new IllegalArgumentException("Service JWT RSA keys must contain at least 2048 bits");

        if (!privateKey.getModulus().equals(publicKey.getModulus())) throw new IllegalArgumentException("Service JWT RSA keys do not match");

        var encoder = NimbusJwtEncoder.withKeyPair(publicKey, privateKey)
                .algorithm(SignatureAlgorithm.RS256)
                .build();

        log.info("Service JWT issuer configured. Issuer: {}, audience: {}", properties.issuer(), properties.audience());

        return new JwtWorkloadTokenIssuer(encoder, properties, Clock.systemUTC());
    }
}