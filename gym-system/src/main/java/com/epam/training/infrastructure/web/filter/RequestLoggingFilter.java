package com.epam.training.infrastructure.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final String TRANSACTION_ID = "transactionId";
    private static final String TRANSACTION_HEADER = "X-Transaction-Id";
    private static final List<String> ALLOWED_QUERY_PARAMETERS = List.of("fromDate", "toDate", "trainerName", "traineeName", "trainingTypeId");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String transactionId = UUID.randomUUID().toString();
        long startTime = System.nanoTime();
        boolean failed = false;

        MDC.put(TRANSACTION_ID, transactionId);

        try {
            response.setHeader(TRANSACTION_HEADER, transactionId);

            log.info("HTTP request received. Method: {}, Endpoint: {}, Content length: {}, Filters: {}",
                    request.getMethod(), request.getRequestURI().replaceAll("[\\r\\n\\t]", "_"),
                    request.getContentLengthLong(), getQueryParameterNames(request));

            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException exception) {
            failed = true;
            throw exception;
        } finally {
            try {
                long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

                int status = failed && response.getStatus() < 400 ? 500 : response.getStatus();
                HttpStatus httpStatus = HttpStatus.resolve(status);
                String message = httpStatus == null ? "Unknown status" : httpStatus.getReasonPhrase();

                log.info("HTTP response completed. Method: {}, Endpoint: {}, Status: {}, Message: {}, Duration: {} ms",
                        request.getMethod(), request.getRequestURI(), status, message, duration);
            } finally {
                MDC.remove(TRANSACTION_ID);
            }
        }
    }

    private List<String> getQueryParameterNames(HttpServletRequest request) {
        String query = request.getQueryString();

        if (query == null || query.isBlank()) return List.of();

        return Arrays.stream(query.split("&"))
                .map(parameter -> parameter.split("=", 2)[0])
                .filter(ALLOWED_QUERY_PARAMETERS::contains)
                .distinct()
                .toList();
    }
}