package com.epam.training.infrastructure.config;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import javax.sql.DataSource;
import java.util.Properties;

@Slf4j
@Configuration
@EnableTransactionManagement
@Import({DataSourceConfig.class,
         DatabaseInitializerConfig.class
})
public class JpaConfig {

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource, Dotenv dotenv){
        log.info("Configuring JPA EntityManagerFactory");

        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();

        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();

        factory.setDataSource(dataSource);

        factory.setPackagesToScan(
                "com.epam.training.infrastructure.persistence.entity",
                "com.epam.training.infrastructure.persistence.converter"
        );

        factory.setPersistenceUnitName("gymSystemPersistenceUnit");
        factory.setJpaVendorAdapter(vendorAdapter);
        factory.setJpaProperties(hibernateProperties(dotenv));

        return factory;
    }

    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory){
        log.info("Configuring JPA TransactionManager");

        return new JpaTransactionManager(entityManagerFactory);
    }

    @Bean
    public static PersistenceExceptionTranslationPostProcessor persistenceExceptionTranslationPostProcessor(){
        return new PersistenceExceptionTranslationPostProcessor();
    }

    private Properties hibernateProperties(Dotenv dotenv) {

        Properties properties = new Properties();

        properties.setProperty("hibernate.hbm2ddl.auto", dotenv.get("HIBERNATE_DDL_AUTO", "validate"));

        properties.setProperty("hibernate.show_sql", dotenv.get("HIBERNATE_SHOW_SQL", "false"));

        properties.setProperty("hibernate.format_sql", dotenv.get("HIBERNATE_FORMAT_SQL", "true"));

        properties.setProperty("hibernate.default_schema", dotenv.get("HIBERNATE_DEFAULT_SCHEMA", "public"));

        properties.setProperty("hibernate.jdbc.time_zone", dotenv.get("HIBERNATE_JDBC_TIME_ZONE", "UTC"));

        return properties;
    }
}