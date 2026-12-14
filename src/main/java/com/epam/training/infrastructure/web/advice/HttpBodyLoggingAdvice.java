package com.epam.training.infrastructure.web.advice;

import com.epam.training.infrastructure.web.dto.request.AddTrainingRequest;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerAssignmentUpdateRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import java.lang.reflect.Type;
import java.util.Collection;

@Slf4j
@RestControllerAdvice
public class HttpBodyLoggingAdvice extends RequestBodyAdviceAdapter implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter parameter, Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                                Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {

        if (MDC.get("transactionId") != null) {
            log.debug("HTTP request body. Type: {}, Summary: {}", body.getClass().getSimpleName(), summarizeRequest(body));
        }

        return body;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {

        if (MDC.get("transactionId") != null) log.debug("HTTP response body. Summary: {}", summarizeResponse(body));

        return body;
    }

    private String summarizeRequest(Object body) {
        return switch (body) {
            case AddTrainingRequest request -> "Duration: " + request.trainingDuration() + " minutes";
            case ProfileStatusRequest request -> "Is active: " + request.isActive();
            case TrainerAssignmentUpdateRequest request -> "Trainer count: " +
                    (request.trainers() == null ? "null" : request.trainers().size());
            default -> "Payload received; field values omitted";
        };
    }

    private String summarizeResponse(Object body) {
        return switch (body) {
            case null -> "Empty response";
            case Collection<?> collection -> "Collection size: " + collection.size();
            case ProblemDetail problem -> "Problem detail. Status: " + problem.getStatus();
            default -> "Type: " + body.getClass().getSimpleName() + "; field values omitted";
        };
    }
}