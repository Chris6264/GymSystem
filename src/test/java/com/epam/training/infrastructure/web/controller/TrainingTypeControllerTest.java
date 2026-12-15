package com.epam.training.infrastructure.web.controller;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.exception.GlobalExceptionHandler;
import com.epam.training.infrastructure.web.filter.RequestLoggingFilter;
import com.epam.training.infrastructure.web.mapper.TrainingTypeWebMapper;
import com.epam.training.infrastructure.web.security.AuthenticationArgumentResolver;
import com.epam.training.infrastructure.web.security.BasicCredentialsResolver;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
class TrainingTypeControllerTest {
    @Test void unexpectedApplicationFailureReturnsGeneric500AndTransactionId() throws Exception {
        var facade=mock(GymFacade.class); var mapper=mock(TrainingTypeWebMapper.class);
        var credentials=new AuthenticationRequest("Test.User","TestPass123");
        when(facade.getTrainingTypes(credentials)).thenThrow(new IllegalStateException("SECRET_INTERNAL_DIAGNOSTIC"));
        var mvc=MockMvcBuilders.standaloneSetup(new TrainingTypeController(facade,mapper))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationArgumentResolver(new BasicCredentialsResolver()))
                .addFilters(new RequestLoggingFilter()).build();
        String header="Basic "+Base64.getEncoder().encodeToString("Test.User:TestPass123".getBytes(StandardCharsets.UTF_8));
        var response=mvc.perform(get("/api/training-types").header("Authorization",header)).andReturn().getResponse();
        assertEquals(500,response.getStatus()); assertNotNull(response.getHeader("X-Transaction-Id"));
        var body=new ObjectMapper().readTree(response.getContentAsString()); assertEquals(500,body.path("status").asInt());
        assertEquals("An unexpected error occurred",body.path("detail").asText()); assertFalse(response.getContentAsString().contains("SECRET_INTERNAL_DIAGNOSTIC"));
        verifyNoInteractions(mapper);
    }
}
