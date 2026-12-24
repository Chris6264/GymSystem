package com.epam.training.infrastructure.config;

import com.epam.training.application.port.out.AccessTokenIssuer;
import com.epam.training.infrastructure.security.JwtTokenIssuer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    @Bean
    public SecretKey jwtSecretKey(JwtProperties properties) {
        byte[] secret;

        try {
            secret = Base64.getDecoder().decode(properties.secret());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("JWT secret must be valid Base64");
        }

        if (secret.length < 32) throw new IllegalArgumentException("JWT secret must contain at least 256 bits");

        return new SecretKeySpec(secret, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return NimbusJwtEncoder.withSecretKey(jwtSecretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        MappedJwtClaimSetConverter claimSetConverter = MappedJwtClaimSetConverter.withDefaults(Map.of());

        decoder.setClaimSetConverter(claims -> {
            if (claims.get(JwtClaimNames.IAT) == null) throw new BadJwtException("Missing required iat claim");
            return claimSetConverter.convert(claims);
        });

        JwtTimestampValidator timestampValidator = new JwtTimestampValidator(Duration.ZERO);
        JwtIssuerValidator issuerValidator = new JwtIssuerValidator(properties.issuer());

        JwtClaimValidator audienceValidator = new JwtClaimValidator<List<String>>("aud",
                audience -> audience != null && audience.contains(properties.audience()));

        JwtClaimValidator expirationValidator = new JwtClaimValidator<Instant>("exp", Objects::nonNull);
        JwtClaimValidator issuedAtValidator = new JwtClaimValidator<Instant>("iat", Objects::nonNull);
        JwtClaimValidator subjectValidator = new JwtClaimValidator<String>("sub", subject -> subject != null && !subject.isBlank());
        JwtClaimValidator tokenIdValidator = new JwtClaimValidator<String>("jti", id -> id != null && !id.isBlank());
        JwtClaimValidator tokenUseValidator = new JwtClaimValidator<String>("token_use", "access"::equals);

        JwtClaimValidator tokenVersionValidator = new JwtClaimValidator<Object>("ver",
                version -> (version instanceof Integer || version instanceof Long)
                        && ((Number) version).longValue() >= 0);

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestampValidator,
                issuerValidator,
                audienceValidator,
                expirationValidator,
                issuedAtValidator,
                subjectValidator,
                tokenIdValidator,
                tokenUseValidator,
                tokenVersionValidator
        ));

        return decoder;
    }

    @Bean
    public AccessTokenIssuer accessTokenIssuer(JwtEncoder jwtEncoder, JwtProperties properties) {
        return new JwtTokenIssuer(jwtEncoder, properties, Clock.systemUTC());
    }
}