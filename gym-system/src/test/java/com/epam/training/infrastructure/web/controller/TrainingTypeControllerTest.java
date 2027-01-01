package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.UserRole;
import com.epam.training.infrastructure.web.exception.GlobalExceptionHandler;
import com.epam.training.infrastructure.web.filter.RequestLoggingFilter;
import com.epam.training.infrastructure.web.mapper.TrainingTypeWebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class TrainingTypeControllerTest {

    @Test
    void unexpectedApplicationFailureReturnsGeneric500AndTransactionId() throws Exception {
        var facade = mock(GymFacade.class);
        var mapper = mock(TrainingTypeWebMapper.class);
        var resolver = mock(HandlerMethodArgumentResolver.class);

        var user = new AuthenticatedUser(1L, "Test.User", UserRole.TRAINEE, true);

        when(resolver.supportsParameter(argThat(parameter -> parameter.getParameterType() == AuthenticatedUser.class))).thenReturn(true);
        when(resolver.resolveArgument(any(), any(), any(), any())).thenReturn(user);

        when(facade.getTrainingTypes(user)).thenThrow(new IllegalStateException("SECRET_INTERNAL_DIAGNOSTIC"));

        var mvc = MockMvcBuilders.standaloneSetup(new TrainingTypeController(facade, mapper))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(resolver)
                .addFilters(new RequestLoggingFilter())
                .build();

        var response = mvc.perform(get("/api/training-types")).andReturn().getResponse();

        assertEquals(500, response.getStatus());
        assertNotNull(response.getHeader("X-Transaction-Id"));

        var body = new ObjectMapper().readTree(response.getContentAsString());

        assertEquals(500, body.path("status").asInt());
        assertEquals("An unexpected error occurred", body.path("detail").asText());
        assertFalse(response.getContentAsString().contains("SECRET_INTERNAL_DIAGNOSTIC"));

        verify(facade).getTrainingTypes(user);
        verifyNoInteractions(mapper);
    }
}