package com.epam.training.infrastructure.web.filter;
import com.epam.training.support.LogCapture;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter=new RequestLoggingFilter();
    @AfterEach void clearMdc() { MDC.clear(); }
    @Test void transactionHeaderMatchesMdcAndLogsAndIsRemoved() throws Exception {
        var request=new MockHttpServletRequest("GET","/api/training-types"); var response=new MockHttpServletResponse();
        var observed=new AtomicReference<String>();
        try(var logs=new LogCapture(RequestLoggingFilter.class.getName())) {
            filter.doFilter(request,response,(req,res)->observed.set(MDC.get("transactionId")));
            String id=response.getHeader("X-Transaction-Id"); assertNotNull(id); assertDoesNotThrow(()->UUID.fromString(id)); assertEquals(id,observed.get());
            assertNull(MDC.get("transactionId")); assertEquals(2,logs.events().size());
            assertTrue(logs.events().stream().allMatch(e->id.equals(e.getMDCPropertyMap().get("transactionId"))));
            assertTrue(logs.messages().contains("Status: 200")); assertTrue(logs.messages().contains("Duration:"));
        }
    }
    @Test void successiveRequestsGetDistinctIdsAndOtherMdcKeysSurvive() throws Exception {
        MDC.put("otherKey","retained"); var one=new MockHttpServletResponse(); var two=new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET","/api/training-types"),one,(req,res)->{});
        filter.doFilter(new MockHttpServletRequest("GET","/api/training-types"),two,(req,res)->{});
        assertNotEquals(one.getHeader("X-Transaction-Id"),two.getHeader("X-Transaction-Id")); assertNull(MDC.get("transactionId")); assertEquals("retained",MDC.get("otherKey"));
    }
    @Test void failureStillClearsMdcAndReportsServerError() throws Exception {
        var request=new MockHttpServletRequest("GET","/api/trainers"); var response=new MockHttpServletResponse();
        try(var logs=new LogCapture(RequestLoggingFilter.class.getName())) {
            assertThrows(ServletException.class,()->filter.doFilter(request,response,(req,res)->{throw new ServletException("test failure");}));
            assertNull(MDC.get("transactionId")); assertNotNull(response.getHeader("X-Transaction-Id")); assertTrue(logs.messages().contains("Status: 500"));
        }
    }
    @Test void queryNamesAreAllowlistedAndValuesNotLogged() throws Exception {
        var request=new MockHttpServletRequest("GET","/api/trainees/Test.User/trainings"); request.setQueryString("fromDate=2026-12-01&trainerName=PRIVATE_NAME&password=SECRET_QUERY&fromDate=2026-12-02");
        request.addHeader("Authorization","Basic SECRET_HEADER");
        try(var logs=new LogCapture(RequestLoggingFilter.class.getName())) {
            filter.doFilter(request,new MockHttpServletResponse(),(req,res)->{});
            assertTrue(logs.messages().contains("Filters: [fromDate, trainerName]"));
            for(String secret: new String[]{"PRIVATE_NAME","SECRET_QUERY","SECRET_HEADER","2026-12-01"}) assertFalse(logs.messages().contains(secret));
        }
    }
    @Test void clientErrorsAreLoggedWithTheirStatus() throws Exception {
        var response=new MockHttpServletResponse();
        try(var logs=new LogCapture(RequestLoggingFilter.class.getName())) {
            filter.doFilter(new MockHttpServletRequest("GET","/api/training-types"),response,(req,res)->response.setStatus(401));
            assertTrue(logs.messages().contains("Status: 401")); assertNull(MDC.get("transactionId"));
        }
    }
}
