package com.epam.training.infrastructure.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import javax.sql.DataSource;

@Configuration
public class DatabaseInitializerConfig {

    @Bean
    @DependsOn("entityManagerFactory")
    public DataSourceInitializer dataSourceInitializer(DataSource dataSource, Dotenv dotenv){
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();

        populator.addScript(new ClassPathResource("db/seed/training_types.sql"));

        populator.setContinueOnError(false);
        populator.setSqlScriptEncoding("UTF-8");

        DataSourceInitializer dataSourceInitializer = new DataSourceInitializer();

        dataSourceInitializer.setDataSource(dataSource);
        dataSourceInitializer.setDatabasePopulator(populator);
        dataSourceInitializer.setEnabled(Boolean.parseBoolean(dotenv.get("DB_INITIALIZE", "true")));

        return dataSourceInitializer;
    }
}
