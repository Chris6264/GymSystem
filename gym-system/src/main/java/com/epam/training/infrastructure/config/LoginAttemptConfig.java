package com.epam.training.infrastructure.config;

import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.application.port.out.LoginAttemptDao;
import com.epam.training.application.security.LoginAttemptService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LoginAttemptProperties.class)
public class LoginAttemptConfig {

    @Bean
    public Clock loginAttemptClock() { return Clock.systemUTC(); }

    @Bean
    public LoginAttemptUseCase loginAttemptService(LoginAttemptDao loginAttemptDao, @Qualifier("loginAttemptClock") Clock clock, LoginAttemptProperties properties) {
        return new LoginAttemptService(loginAttemptDao, clock, properties.maxAttempts(), properties.lockDuration());
    }
}