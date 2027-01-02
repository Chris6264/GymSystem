package com.epam.training.workload.infrastructure.web.exception;

import com.epam.training.workload.application.exception.WorkloadNotFoundException;
import com.epam.training.workload.domain.exception.ValidationException;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleRequestValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = createProblem(HttpStatus.BAD_REQUEST, "Request validation failed");

        problem.setProperty("errors", errors);

        return problem;
    }

    @ExceptionHandler({HandlerMethodValidationException.class, MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ProblemDetail handleInvalidParameters() {
        return createProblem(HttpStatus.BAD_REQUEST, "Invalid request parameters");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMalformedJson() {
        return createProblem(HttpStatus.BAD_REQUEST, "Malformed JSON or invalid request body");
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail handleDomainValidation() {
        return createProblem(HttpStatus.BAD_REQUEST, "Invalid workload request");
    }

    @ExceptionHandler(WorkloadNotFoundException.class)
    public ProblemDetail handleWorkloadNotFound() {
        return createProblem(HttpStatus.NOT_FOUND, "Trainer workload not found");
    }

    @ExceptionHandler(WorkloadConflictException.class)
    public ProblemDetail handleWorkloadConflict() {
        return createProblem(HttpStatus.CONFLICT, "Workload operation conflicts with current state");
    }

    @ExceptionHandler(DataAccessException.class)
    public ProblemDetail handlePersistenceError() {
        return createProblem(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to process workload");
    }

    private ProblemDetail createProblem(HttpStatus status, String detail) {
        if (status.is5xxServerError()) log.error("Workload request failed. Status: {}, reason: {}", status.value(), detail);
        else log.warn("Workload request rejected. Status: {}, reason: {}", status.value(), detail);

        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}