package com.epam.training.support;

import com.epam.training.infrastructure.config.WebConfig;
import com.epam.training.infrastructure.web.filter.RequestLoggingFilter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Uses the same root/web context split as embedded Tomcat, with the isolated test database. */
public abstract class AbstractRestIntegrationTest extends AbstractJpaIntegrationTest {
    protected MockMvc mvc;
    protected AnnotationConfigWebApplicationContext webContext;
    protected final ObjectMapper json = new ObjectMapper();

    @BeforeAll protected void startWebContext() {
        webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(context);
        webContext.setServletContext(new MockServletContext());
        webContext.register(WebConfig.class);
        webContext.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .addFilter(new RequestLoggingFilter(), "/api/*").build();
    }
    @AfterAll protected void stopWebContext() { if (webContext != null) webContext.close(); }

    public record Credentials(String username, String password) {
        public String authorization() { return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8)); }
        @Override public String toString() { return "Credentials[username=" + username + ", password=REDACTED]"; }
    }
    protected MvcResult call(String method, String path, Credentials credentials, Object payload, int expectedStatus) throws Exception {
        return callWithHeader(method,path,credentials==null ? null : credentials.authorization(),payload,expectedStatus);
    }
    protected MvcResult callWithHeader(String method, String path, String authorization, Object payload, int expectedStatus) throws Exception {
        var request=MockMvcRequestBuilders.request(HttpMethod.valueOf(method), URI.create(path));
        if (authorization!=null) request.header("Authorization",authorization);
        if (payload!=null) request.contentType("application/json").content(payload instanceof String raw ? raw : json.writeValueAsString(payload));
        var result=mvc.perform(request).andReturn();
        assertEquals(expectedStatus,result.getResponse().getStatus(),()->method+" "+path+" returned unexpected status");
        if (path.startsWith("/api/")) {
            assertNotNull(result.getResponse().getHeader("X-Transaction-Id"));
            assertDoesNotThrow(()->UUID.fromString(result.getResponse().getHeader("X-Transaction-Id")));
            assertNull(MDC.get("transactionId"),"MDC must be removed after each request");
        }
        return result;
    }
    protected JsonNode body(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)); }
    protected void noBody(MvcResult result) { assertEquals(0,result.getResponse().getContentAsByteArray().length); }
    protected JsonNode problem(MvcResult result,int status) throws Exception {
        assertNotNull(result.getResponse().getContentType());
        assertTrue(result.getResponse().getContentType().startsWith("application/problem+json"));
        var problem=body(result); assertEquals(status,problem.path("status").asInt());
        assertFalse(problem.path("detail").asText().isBlank()); return problem;
    }
    protected Credentials registerTrainee(String first,String last) throws Exception {
        return registration(call("POST","/api/trainees",null,Map.of("firstName",first,"lastName",last,"dateOfBirth","2000-05-15","address","Test address"),200));
    }
    protected Credentials registerTrainer(String first,String last,long specialization) throws Exception {
        return registration(call("POST","/api/trainers",null,Map.of("firstName",first,"lastName",last,"specializationId",specialization),200));
    }
    protected Credentials registration(MvcResult result) throws Exception {
        var data=body(result); assertEquals(2,data.size()); assertTrue(data.hasNonNull("username")); assertTrue(data.hasNonNull("password"));
        assertEquals(10,data.path("password").asText().length()); assertEquals("no-store",result.getResponse().getHeader("Cache-Control"));
        return new Credentials(data.path("username").asText(),data.path("password").asText());
    }
    protected String trainee(Credentials c) { return "/api/trainees/"+c.username(); }
    protected String trainer(Credentials c) { return "/api/trainers/"+c.username(); }
    protected long count(String table) { return jdbcTemplate.queryForObject("SELECT count(*) FROM public."+table,Long.class); }
    protected Map<String,Object> training(Credentials trainee,Credentials trainer,String name,String date,long minutes) {
        return Map.of("traineeUsername",trainee.username(),"trainerUsername",trainer.username(),"trainingName",name,"trainingDate",date,"trainingDuration",minutes);
    }
}
