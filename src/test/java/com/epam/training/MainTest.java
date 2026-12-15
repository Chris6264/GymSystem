package com.epam.training;

import com.epam.training.infrastructure.web.server.EmbeddedTomcatServer;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MainTest {

    @Mock
    private AnnotationConfigApplicationContext context;

    @Mock
    private Dotenv dotenv;

    @Mock
    private EmbeddedTomcatServer server;

    @Mock
    private Main.ServerFactory serverFactory;

    @Mock
    private Consumer<Thread> shutdownHookRegistrar;

    @BeforeEach
    void setUp() {
        when(context.getBean(Dotenv.class)).thenReturn(dotenv);
    }

    private void configureServer() throws Exception {
        when(dotenv.get("SERVER_PORT", "8080")).thenReturn("8080");
        when(serverFactory.create(context, 8080)).thenReturn(server);
    }

    @Test
    void shouldStartApplicationSuccessfully() throws Exception {
        configureServer();

        assertDoesNotThrow(() -> Main.run(context, serverFactory, shutdownHookRegistrar));

        var order = inOrder(server, context);
        order.verify(server).start();
        order.verify(server).await();
        order.verify(server).stop();
        order.verify(context).close();

        verify(shutdownHookRegistrar).accept(any(Thread.class));
        verify(serverFactory).create(context, 8080);
    }

    @Test
    void shouldUseConfiguredServerPort() throws Exception {
        when(dotenv.get("SERVER_PORT", "8080")).thenReturn("9090");
        when(serverFactory.create(context, 9090)).thenReturn(server);

        Main.run(context, serverFactory, shutdownHookRegistrar);

        verify(serverFactory).create(context, 9090);
        verify(server).start();
        verify(context).close();
    }

    @Test
    void shouldCloseContextWhenPortIsInvalid() {
        when(dotenv.get("SERVER_PORT", "8080")).thenReturn("invalid");

        assertThrows(NumberFormatException.class,
                () -> Main.run(context, serverFactory, shutdownHookRegistrar));

        verify(context).close();
        verifyNoInteractions(serverFactory, server, shutdownHookRegistrar);
    }

    @Test
    void shouldCloseContextWhenServerCreationFails() throws Exception {
        when(dotenv.get("SERVER_PORT", "8080")).thenReturn("8080");
        when(serverFactory.create(context, 8080))
                .thenThrow(new IllegalStateException("Server creation failed"));

        var exception = assertThrows(IllegalStateException.class,
                () -> Main.run(context, serverFactory, shutdownHookRegistrar));

        assertEquals("Server creation failed", exception.getMessage());
        verify(context).close();
        verifyNoInteractions(server, shutdownHookRegistrar);
    }

    @Test
    void shouldCleanUpWhenServerStartupFails() throws Exception {
        configureServer();
        doThrow(new IllegalStateException("Startup failed")).when(server).start();

        var exception = assertThrows(IllegalStateException.class,
                () -> Main.run(context, serverFactory, shutdownHookRegistrar));

        assertEquals("Startup failed", exception.getMessage());

        verify(server).start();
        verify(server, never()).await();
        verify(server).stop();
        verify(context).close();
    }

    @Test
    void shouldCleanUpWhenAwaitFails() throws Exception {
        configureServer();
        doThrow(new IllegalStateException("Await failed")).when(server).await();

        assertThrows(IllegalStateException.class,
                () -> Main.run(context, serverFactory, shutdownHookRegistrar));

        verify(server).stop();
        verify(context).close();
    }

    @Test
    void shouldCloseContextEvenWhenServerStopFails() throws Exception {
        configureServer();
        doThrow(new IllegalStateException("Stop failed")).when(server).stop();

        assertDoesNotThrow(() -> Main.run(context, serverFactory, shutdownHookRegistrar));

        verify(server).stop();
        verify(context).close();
    }

    @Test
    void shouldRegisterShutdownHook() throws Exception {
        configureServer();

        Main.run(context, serverFactory, shutdownHookRegistrar);

        var captor = ArgumentCaptor.forClass(Thread.class);
        verify(shutdownHookRegistrar).accept(captor.capture());

        assertNotNull(captor.getValue());
    }

    @Test
    void shouldNotStopServerTwiceWhenShutdownHookRuns() throws Exception {
        configureServer();

        Main.run(context, serverFactory, shutdownHookRegistrar);

        var captor = ArgumentCaptor.forClass(Thread.class);
        verify(shutdownHookRegistrar).accept(captor.capture());

        captor.getValue().run();

        verify(server, times(1)).stop();
        verify(context, times(1)).close();
    }

    @Test
    void shouldCleanUpWhenShutdownHookRegistrationFails() throws Exception {
        configureServer();

        doThrow(new IllegalStateException("Shutdown hook registration failed"))
                .when(shutdownHookRegistrar).accept(any(Thread.class));

        assertThrows(IllegalStateException.class,
                () -> Main.run(context, serverFactory, shutdownHookRegistrar));

        verify(server, never()).start();
        verify(server).stop();
        verify(context).close();
    }
}