package com.epam.training.infrastructure.web.advice;
import com.epam.training.infrastructure.web.dto.request.AddTrainingRequest;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerAssignmentUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerReferenceRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class HttpBodyLoggingAdviceTest {
    private final HttpBodyLoggingAdvice advice=new HttpBodyLoggingAdvice();
    @AfterEach void clearContext() { MDC.clear(); }
    private Object read(Object body) { return advice.afterBodyRead(body,null,null,null,null); }
    private Object write(Object body) { return advice.beforeBodyWrite(body,null,null,null,null,null); }
    @Test void supportsRequestAndResponseAdvice() { assertTrue(advice.supports(null,null,null)); assertTrue(advice.supports(null,null)); }
    @Test void requestSummariesIncludeOnlyAllowedValuesAndReturnOriginalObject() {
        MDC.put("transactionId","test-id");
        var training=new AddTrainingRequest("SECRET_TRAINEE","SECRET_TRAINER","SECRET_NAME",LocalDate.of(2026,12,14),60L);
        var status=new ProfileStatusRequest(false); var assigned=new TrainerAssignmentUpdateRequest(List.of(new TrainerReferenceRequest("SECRET_ASSIGNED")));
        var password = new ChangePasswordRequest(
                "SECRET_CURRENT_PASSWORD",
                "SECRET_PASSWORD"
        );
        try(var logs=new LogCapture(HttpBodyLoggingAdvice.class.getName())) {
            for(var body:List.of(training,status,assigned,new TrainerAssignmentUpdateRequest(null),password)) assertSame(body,read(body));
            var messages=logs.messages(); assertTrue(messages.contains("Duration: 60 minutes")); assertTrue(messages.contains("Is active: false"));
            assertTrue(messages.contains("Trainer count: 1")); assertTrue(messages.contains("Trainer count: null")); assertTrue(messages.contains("ChangePasswordRequest")); assertFalse(messages.contains("SECRET_"));
            assertTrue(logs.events().stream().allMatch(e->"test-id".equals(e.getMDCPropertyMap().get("transactionId"))));
        }
    }
    @Test void responseSummariesRedactRegistrationAndProblemDetails() {
        MDC.put("transactionId","test-id");
        var registration = new RegistrationResponse(
                "SECRET_USER",
                "SECRET_INITIAL",
                "SECRET_ACCESS_TOKEN",
                "Bearer",
                900
        ); var problem=ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"SECRET_DETAIL");
        try(var logs=new LogCapture(HttpBodyLoggingAdvice.class.getName())) {
            assertSame(registration,write(registration)); assertSame(problem,write(problem)); assertNull(write(null));
            var list=List.of(registration,registration); assertSame(list,write(list)); var messages=logs.messages();
            assertTrue(messages.contains("RegistrationResponse")); assertTrue(messages.contains("Collection size: 2")); assertTrue(messages.contains("Status: 400")); assertTrue(messages.contains("Empty response")); assertFalse(messages.contains("SECRET_"));
        }
    }
    @Test void callsOutsideTransactionDoNotLogBody() {
        MDC.remove("transactionId"); try(var logs=new LogCapture(HttpBodyLoggingAdvice.class.getName())) { var body = new ChangePasswordRequest("SECRET_CURRENT", "SECRET_NEW"); assertSame(body,read(body)); assertSame(body,write(body)); assertTrue(logs.events().isEmpty()); }
    }
}
