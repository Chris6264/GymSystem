package com.epam.training.infrastructure.web.filter;

import com.epam.training.support.LogCapture;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class RequestLoggingEdgeCasesTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    @Test void failurePreservesExistingErrorStatus() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/trainings");
        request.setQueryString(" ");
        var response = new MockHttpServletResponse();
        try (var logs = new LogCapture(RequestLoggingFilter.class.getName())) {
            assertThrows(ServletException.class, () -> filter.doFilter(request, response, (req, res) -> {
                response.setStatus(403);
                throw new ServletException("failure");
            }));
            assertTrue(logs.messages().contains("Status: 403"));
            assertTrue(logs.messages().contains("Filters: []"));
            assertNull(MDC.get("transactionId"));
        }
    }
    @Test void unknownStatusIsLoggedWithoutFailing() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/trainings");
        var response = new MockHttpServletResponse();
        try (var logs = new LogCapture(RequestLoggingFilter.class.getName())) {
            filter.doFilter(request, response, (req, res) -> response.setStatus(599));
            assertTrue(logs.messages().contains("Unknown status"));
            assertNull(MDC.get("transactionId"));
        }
    }
}
