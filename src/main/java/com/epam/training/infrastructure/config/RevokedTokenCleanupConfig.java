package com.epam.training.infrastructure.config;

import com.epam.training.application.port.in.RevokedTokenCleanupUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import com.epam.training.application.service.RevokedTokenCleanupService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class RevokedTokenCleanupConfig {

    @Bean
    public RevokedTokenCleanupUseCase revokedTokenCleanupUseCase(RevokedTokenDao revokedTokenDao, @Value("${gym.security.jwt.revocation-retention-buffer:PT1M}") String retentionBuffer) {
        return new RevokedTokenCleanupService(
                revokedTokenDao,
                Clock.systemUTC(),
                Duration.parse(retentionBuffer));
    }
}