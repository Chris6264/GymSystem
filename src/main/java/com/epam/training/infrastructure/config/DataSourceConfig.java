package com.epam.training.infrastructure.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class DataSourceConfig {

    @Bean
    public Dotenv dotenv(){
        return Dotenv.configure()
                .ignoreIfMissing()
                .load();
    }

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource(Dotenv dotenv){
        log.info("Configuration PostgreSQL DataSource");

        String jdbcUrl = String.format(
                "jdbc:postgresql://%s:%s/%s",
                dotenv.get("DB_HOST", "localhost"),
                dotenv.get("DB_PORT", "5433"),
                requireVariable(dotenv, "DB_NAME")
        );

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(jdbcUrl);
        config.setUsername(requireVariable(dotenv,"DB_USER"));
        config.setPassword(requireVariable(dotenv, "DB_PASSWORD"));
        config.setDriverClassName("org.postgresql.Driver");

        config.setPoolName(dotenv.get("DB_POOL_NAME", "GymSystemPool"));
        config.setMaximumPoolSize(Integer.parseInt(dotenv.get("DB_POOL_MAX_SIZE", "10")));
        config.setMinimumIdle(Integer.parseInt(dotenv.get("DB_POOL_MIN_IDLE", "2")));
        config.setConnectionTimeout(Long.parseLong(dotenv.get("DB_CONNECTION_TIMEOUT", "30000")));
        config.setIdleTimeout(Long.parseLong(dotenv.get("DB_IDLE_TIMEOUT", "600000")));
        config.setMaxLifetime(Long.parseLong(dotenv.get("DB_MAX_LIFETIME", "1800000")));

        HikariDataSource dataSource = new HikariDataSource(config);


        log.info("DataSource initialized successfully. Pool: {}", config.getPoolName());

        return dataSource;
    }

    private String requireVariable(Dotenv dotenv, String key){
        String value = dotenv.get(key);

        if (value == null || value.isBlank()) throw new IllegalStateException("Required environment variable is missing:"  + key);

        return value;
    }
}
