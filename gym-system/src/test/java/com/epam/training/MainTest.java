package com.epam.training;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class MainTest {
    @Test
    void shouldStartSpringBootApplication() {
        String[] args = {};

        try (var springApplication = mockStatic(SpringApplication.class)) {
            Main.main(args);

            springApplication.verify(() -> SpringApplication.run(Main.class, args));
        }
    }
}