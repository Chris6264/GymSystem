package com.epam.training.infrastructure.web.exception;

import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;
import static org.junit.jupiter.api.Assertions.*;

class ExceptionHandlerEdgeCasesTest {
    @Test void unknownServerStatusUsesGenericLogMessage() {
        var handler = new GlobalExceptionHandler();
        var request = new ServletWebRequest(new MockHttpServletRequest(), new MockHttpServletResponse());
        var status = HttpStatusCode.valueOf(599);
        var problem = ProblemDetail.forStatusAndDetail(status, "Failure");
        try (var logs = new LogCapture(GlobalExceptionHandler.class.getName())) {
            var response = handler.handleExceptionInternal(new IllegalStateException(), problem, new HttpHeaders(), status, request);
            assertNotNull(response);
            assertEquals(599, response.getStatusCode().value());
            assertSame(problem, response.getBody());
            assertTrue(logs.messages().contains("HTTP request failed"));
        }
    }
}
