package com.epam.training;

import com.epam.training.infrastructure.config.Config;
import com.epam.training.infrastructure.web.server.EmbeddedTomcatServer;
import io.github.cdimascio.dotenv.Dotenv;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Slf4j
public class Main {

    public static void main(String[] args) throws Exception {
        log.info("Starting Gym System");

        var context = new AnnotationConfigApplicationContext(Config.class);

        try {
            run(context, EmbeddedTomcatServer::new, hook -> Runtime.getRuntime().addShutdownHook(hook));
        } catch (Exception exception) {
            log.error("Gym System startup failed", exception);
            System.exit(1);
        }
    }

    static void run(AnnotationConfigApplicationContext context,
                    ServerFactory serverFactory,
                    Consumer<Thread> shutdownHookRegistrar) throws Exception {

        EmbeddedTomcatServer server;

        try {
            Dotenv dotenv = context.getBean(Dotenv.class);
            int port = Integer.parseInt(dotenv.get("SERVER_PORT", "8080"));
            server = serverFactory.create(context, port);
        } catch (Exception exception) {
            context.close();
            throw exception;
        }

        AtomicBoolean stopped = new AtomicBoolean();

        Runnable shutdown = () -> {
            if (!stopped.compareAndSet(false, true)) return;

            log.info("Stopping Gym System");

            try {
                server.stop();
            } catch (Exception exception) {
                log.error("Error stopping Tomcat", exception);
            } finally {
                context.close();
            }
        };

        try {
            shutdownHookRegistrar.accept(new Thread(shutdown));

            server.start();
            log.info("Gym System initialized successfully");
            server.await();
        } finally {
            shutdown.run();
        }
    }

    @FunctionalInterface
    interface ServerFactory {
        EmbeddedTomcatServer create(AnnotationConfigApplicationContext context, int port) throws Exception;
    }
}