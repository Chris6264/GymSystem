package com.epam.training.infrastructure.web.security;

import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityExceptionHandlerTest {

    @Mock
    private HandlerExceptionResolver exceptionResolver;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private SecurityExceptionHandler handler;

    @Test
    void shouldDelegateAuthenticationException() {

        handler.commence(request, response,
                new BadCredentialsException("Invalid username or password"));

        verify(exceptionResolver).resolveException(
                same(request),
                same(response),
                isNull(),
                argThat(exception ->
                        exception instanceof AuthenticationException
                                && "Invalid credentials".equals(exception.getMessage()))
        );
    }

    @Test
    void shouldDelegateAccessDeniedException() {

        handler.handle(request, response,
                new AccessDeniedException("Insufficient permissions"));

        verify(exceptionResolver).resolveException(
                same(request),
                same(response),
                isNull(),
                argThat(exception ->
                        exception instanceof AuthorizationException
                                && "Access denied".equals(exception.getMessage()))
        );
    }
}