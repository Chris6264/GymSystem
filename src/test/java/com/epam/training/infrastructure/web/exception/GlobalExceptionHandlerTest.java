package com.epam.training.infrastructure.web.exception;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler=new GlobalExceptionHandler();
    @Test void knownErrorsMapToProblemDetail() {
        var missing=handler.handleResourceNotFound(new ResourceNotFoundException("Trainee not found")); assertEquals(404,missing.getStatus()); assertEquals("Trainee not found",missing.getDetail());
        var forbidden=handler.handleAuthorization(new AuthorizationException("Access denied")); assertEquals(403,forbidden.getStatus());
        var conflict=handler.handleConflict(new ConflictException("Already active")); assertEquals(409,conflict.getStatus());
        var validation=handler.handleValidation(new ValidationException("Invalid input")); assertEquals(400,validation.getStatus());
    }
    @Test void authenticationFailureDoesNotExposeOriginalExceptionMessage() {
        var result=handler.handleAuthentication(new AuthenticationException("SECRET_CREDENTIAL_VALUE"));
        assertEquals(401,result.getStatusCode().value()); assertEquals("Invalid credentials",result.getBody().getDetail());
        assertTrue(result.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE).startsWith("Basic "));
    }
    @Test void unexpectedErrorsAreGenericAndDoNotLogExceptionMessage() {
        try(var logs=new LogCapture(GlobalExceptionHandler.class.getName())) {
            var problem=handler.handleUnexpectedException(new IllegalStateException("SECRET_INTERNAL_ERROR"));
            assertEquals(500,problem.getStatus()); assertEquals("An unexpected error occurred",problem.getDetail());
            assertFalse(logs.messages().contains("SECRET_INTERNAL_ERROR")); assertTrue(logs.messages().contains("IllegalStateException"));
            assertTrue(logs.events().stream().noneMatch(e->e.getThrowableProxy()!=null&&String.valueOf(e.getThrowableProxy().getMessage()).contains("SECRET_INTERNAL_ERROR")));
        }
    }
    @SuppressWarnings("unused") private void endpoint(String request) {}
    @Test void validationGroupsRepeatedFieldErrorsAndGlobalErrorsWithoutRejectedValues() throws Exception {
        var binding=new BeanPropertyBindingResult(new Object(),"request");
        binding.addError(new FieldError("request","firstName","SECRET_REJECTED_VALUE",false,null,null,"must not be blank"));
        binding.addError(new FieldError("request","firstName","SECRET_REJECTED_VALUE",false,null,null,"invalid length"));
        binding.addError(new ObjectError("request","invalid combination"));
        var parameter=new MethodParameter(getClass().getDeclaredMethod("endpoint",String.class),0);
        var ex=new MethodArgumentNotValidException(parameter,binding);
        var webRequest=new ServletWebRequest(new MockHttpServletRequest(),new MockHttpServletResponse());
        var response=handler.handleMethodArgumentNotValid(ex,new HttpHeaders(),HttpStatus.BAD_REQUEST,webRequest);
        assertEquals(400,response.getStatusCode().value()); var problem=assertInstanceOf(ProblemDetail.class,response.getBody());
        assertEquals("Validation failed",problem.getTitle()); var errors=assertInstanceOf(Map.class,problem.getProperties().get("errors"));
        assertEquals(List.of("must not be blank","invalid length"),errors.get("firstName")); assertEquals(List.of("invalid combination"),errors.get("_global"));
        assertFalse(problem.toString().contains("SECRET_REJECTED_VALUE"));
    }
}
