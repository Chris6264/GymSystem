package com.epam.training.infrastructure.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class DataSourceCheck {

    public static void main(String[] args) {

        try (var context =
                     new AnnotationConfigApplicationContext(
                             JpaConfig.class)) {

            EntityManagerFactory factory =
                    context.getBean(EntityManagerFactory.class);

            System.out.println(
                    "EntityManagerFactory open: " + factory.isOpen());

            System.out.println("Mapped entities:");

            factory.getMetamodel()
                    .getEntities()
                    .forEach(entity ->
                            System.out.println(
                                    " - " + entity.getName())
                    );

            try (EntityManager entityManager =
                         factory.createEntityManager()) {

                Object database = entityManager
                        .createNativeQuery("SELECT current_database()")
                        .getSingleResult();

                System.out.println("Database: " + database);
            }
        }
    }
}