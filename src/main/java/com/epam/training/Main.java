package com.epam.training;

import com.epam.training.infrastructure.config.Config;
import com.epam.training.infrastructure.web.server.EmbeddedTomcatServer;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

@Slf4j
public class Main {

    public static void main(String[] args) throws Exception {

        log.info("Starting Gym System");

        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class);

        Dotenv dotenv = context.getBean(Dotenv.class);

        int port = Integer.parseInt(dotenv.get("SERVER_PORT","8080"));

        EmbeddedTomcatServer server;

        try {
            server = new EmbeddedTomcatServer(context,port);
        } catch (Exception exception) {
            context.close();
            throw exception;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Stopping Gym System");

            try {
                server.stop();
            } catch (Exception exception) {
                log.error("Error stopping Tomcat", exception);
            }finally {
                context.close();
            }
        }));

        try {
            server.start();

            log.info("Gym System initialized successfully");

            server.await();
        } catch (Exception exception) {
            log.error("Gym System startup failed", exception);
            System.exit(1);
        }
    }
}