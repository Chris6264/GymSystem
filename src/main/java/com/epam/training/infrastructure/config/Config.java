package com.epam.training.infrastructure.config;

import org.springframework.context.annotation.*;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

@Configuration
@Import(JpaConfig.class)
@ComponentScan(basePackages = {
        "com.epam.training.application",
        "com.epam.training.infrastructure.persistence.dao.jpa",
        "com.epam.training.infrastructure.security"
})
    public class Config {

    @Bean
    public static PropertySourcesPlaceholderConfigurer propertyConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }
}
