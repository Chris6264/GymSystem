package com.epam.training.workload.infrastructure.web.exception;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturnBadRequestForInvalidParameters() {
        var problem = handler.handleInvalidParameters();

        assertEquals(400, problem.getStatus());
        assertEquals("Invalid request parameters", problem.getDetail());
    }

    @Test
    void shouldReturnBadRequestForMalformedJson() {
        var problem = handler.handleMalformedJson();

        assertEquals(400, problem.getStatus());
        assertEquals("Malformed JSON or invalid request body", problem.getDetail());
    }

    @Test
    void shouldReturnBadRequestForDomainValidation() {
        var problem = handler.handleDomainValidation();

        assertEquals(400, problem.getStatus());
        assertEquals("Invalid workload request", problem.getDetail());
    }

    @Test
    void shouldReturnNotFoundForMissingWorkload() {
        var problem = handler.handleWorkloadNotFound();

        assertEquals(404, problem.getStatus());
        assertEquals("Trainer workload not found", problem.getDetail());
    }

    @Test
    void shouldReturnConflictForIncompatibleUpdate() {
        var problem = handler.handleWorkloadConflict();

        assertEquals(409, problem.getStatus());
        assertEquals("Workload operation conflicts with current state",
                problem.getDetail());
    }

    @Test
    void shouldReturnInternalServerErrorForPersistenceFailure() {
        var problem = handler.handlePersistenceError();

        assertEquals(500, problem.getStatus());
        assertEquals("Unable to process workload", problem.getDetail());
    }

    @Test
    void shouldReturnFieldValidationErrors() {
        var bindingResult = new BeanPropertyBindingResult(
                new Object(), "request"
        );

        bindingResult.addError(new FieldError(
                "request", "trainerUsername", "must not be blank"
        ));

        bindingResult.addError(new FieldError(
                "request", "trainingDuration", "must be greater than 0"
        ));

        var exception = mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult()).thenReturn(bindingResult);

        var problem = handler.handleRequestValidation(exception);

        assertEquals(400, problem.getStatus());
        assertNotNull(problem.getProperties());

        assertEquals(Map.of(
                "trainerUsername", "must not be blank",
                "trainingDuration", "must be greater than 0"
        ), problem.getProperties().get("errors"));
    }

    @Test
    void shouldLogRejectedRequestsAndPersistenceFailures() {
        Logger logger = (Logger) LoggerFactory.getLogger(
                GlobalExceptionHandler.class
        );

        Level previousLevel = logger.getLevel();

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();

        logger.addAppender(appender);
        logger.setLevel(Level.WARN);

        try {
            handler.handleInvalidParameters();
            handler.handlePersistenceError();

            List<ILoggingEvent> events = appender.list;

            assertEquals(2, events.size());

            assertEquals(Level.WARN, events.get(0).getLevel());
            assertEquals(Level.ERROR, events.get(1).getLevel());

            assertTrue(events.get(0).getFormattedMessage()
                    .contains("Workload request rejected"));

            assertTrue(events.get(1).getFormattedMessage()
                    .contains("Workload request failed"));

            assertNull(events.get(1).getThrowableProxy());

        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
    }
}