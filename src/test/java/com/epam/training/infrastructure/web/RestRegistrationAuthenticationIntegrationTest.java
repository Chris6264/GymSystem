package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class RestRegistrationAuthenticationIntegrationTest extends AbstractRestIntegrationTest {
    @Test void traineeRegistrationOptionalFieldsAndGlobalUsernameUniqueness() throws Exception {
        var first=registration(call("POST","/api/trainees",null,Map.of("firstName","Alex","lastName","Smith"),200));
        var second=registerTrainer("Alex","Smith",1L);
        var third=registerTrainee("Alex","Smith");
        assertEquals("Alex.Smith",first.username()); assertEquals("Alex.Smith1",second.username()); assertEquals("Alex.Smith2",third.username());
        assertEquals(3L,count("users")); assertEquals(2L,count("trainees")); assertEquals(1L,count("trainers"));
        var profile=body(call("GET",trainee(first),first,null,200));
        assertTrue(profile.path("dateOfBirth").isNull() || profile.path("dateOfBirth").isMissingNode());
        assertTrue(profile.path("address").isNull() || profile.path("address").isMissingNode());
        assertTrue(profile.path("isActive").asBoolean());
        var stored=context.getBean(UserDao.class).selectByUsername(first.username()).orElseThrow();
        assertNotEquals(first.password(),stored.password()); assertTrue(stored.password().startsWith("$2"));
    }
    @Test void trainerRegistrationPersistsSpecialization() throws Exception {
        var user=registerTrainer("Daniel","Smith",2L);
        var profile=body(call("GET",trainer(user),user,null,200));
        assertEquals(2L,profile.path("specialization").path("trainingTypeId").asLong());
        assertEquals("Strength",profile.path("specialization").path("trainingTypeName").asText()); assertEquals(0,profile.path("trainees").size());
    }
    @Test void traineeRegistrationRejectsRequiredFieldsAndFutureDate() throws Exception {
        var invalid=problem(call("POST","/api/trainees",null,Map.of(),400),400);
        assertTrue(invalid.path("errors").has("firstName")); assertTrue(invalid.path("errors").has("lastName"));
        problem(call("POST","/api/trainees",null,Map.of("firstName","A","lastName","B","dateOfBirth","2999-01-01"),400),400);
        problem(call("POST","/api/trainees",null,Map.of("firstName","A","lastName","B","address"," "),400),400);
        problem(call("POST","/api/trainees",null,Map.of("firstName","A".repeat(101),"lastName","B"),400),400);
        assertEquals(0L,count("users"));
    }
    @Test void trainerRegistrationRejectsInvalidAndMissingSpecialization() throws Exception {
        problem(call("POST","/api/trainers",null,Map.of("firstName","A","lastName","B"),400),400);
        problem(call("POST","/api/trainers",null,Map.of("firstName","A","lastName","B","specializationId",0),400),400);
        problem(call("POST","/api/trainers",null,Map.of("firstName","A","lastName","B","specializationId",999999),404),404);
        assertEquals(0L,count("users"));
    }
    @Test void malformedJsonReturnsProblemWithoutEchoingBody() throws Exception {
        var result=call("POST","/api/trainees",null,"{\"password\":\"SECRET_MALFORMED\"",400);
        assertEquals("Malformed JSON or invalid request body",problem(result,400).path("detail").asText());
        assertFalse(result.getResponse().getContentAsString().contains("SECRET_MALFORMED"));
    }
    @Test void validCredentialsAuthenticateBothRoles() throws Exception {
        var trainee=registerTrainee("John","Smith"); var trainer=registerTrainer("Jane","Smith",1L);
        for(var user:new Credentials[]{trainee,trainer}) {
            var response=call("GET","/api/auth/login",user,null,200); noBody(response); assertEquals("no-store",response.getResponse().getHeader("Cache-Control"));
        }
    }
    @ParameterizedTest @ValueSource(strings={"Bearer invalid","Basic !!!","Basic dXNlcjo=","Basic YWJj"})
    void malformedBasicCredentialsReturn401(String header) throws Exception {
        var result=callWithHeader("GET","/api/auth/login",header,null,401); assertEquals("Invalid credentials",problem(result,401).path("detail").asText());
        assertTrue(result.getResponse().getHeader("WWW-Authenticate").startsWith("Basic "));
    }
    @Test void missingAndWrongCredentialsAreIndistinguishable() throws Exception {
        var user=registerTrainee("John","Smith"); var missing=call("GET","/api/auth/login",null,null,401);
        var wrong=call("GET","/api/auth/login",new Credentials(user.username(),"IncorrectPassword"),null,401);
        var unknown=call("GET","/api/auth/login",new Credentials("Nobody.Unknown","IncorrectPassword"),null,401);
        assertEquals(problem(missing,401).path("detail"),problem(wrong,401).path("detail")); assertEquals(problem(wrong,401).path("detail"),problem(unknown,401).path("detail"));
    }
    @Test void passwordChangeInvalidatesOldPasswordAndStoresOnlyHash() throws Exception {
        var user=registerTrainer("Jane","Smith",1L); String replacement="NewSecretPass123!";
        noBody(call("PUT","/api/auth/password",user,Map.of("newPassword",replacement),200));
        problem(call("GET","/api/auth/login",user,null,401),401);
        noBody(call("GET","/api/auth/login",new Credentials(user.username(),replacement),null,200));
        var stored=context.getBean(UserDao.class).selectByUsername(user.username()).orElseThrow(); assertNotEquals(replacement,stored.password()); assertTrue(stored.password().startsWith("$2"));
    }
    @Test void passwordChangeRejectsInvalidAndSamePasswordWithoutMutation() throws Exception {
        var user=registerTrainee("John","Smith");
        for(String password:new String[]{"","short",user.password(),"é".repeat(37)}) problem(call("PUT","/api/auth/password",user,Map.of("newPassword",password),400),400);
        problem(call("PUT","/api/auth/password",user,Map.of(),400),400);
        problem(call("PUT","/api/auth/password",null,Map.of("newPassword","Replacement123"),401),401);
        noBody(call("GET","/api/auth/login",user,null,200));
    }
    @Test void passwordsAndBasicHeadersNeverAppearInRequestLogs() throws Exception {
        try(var logs=new LogCapture(Logger.ROOT_LOGGER_NAME)) {
            var user=registerTrainee("John","Smith"); String next="LOG_SECRET_Replacement123"; String wrong="LOG_SECRET_Wrong123";
            noBody(call("PUT","/api/auth/password",user,Map.of("newPassword",next),200));
            var bad=new Credentials(user.username(),wrong); problem(call("GET","/api/auth/login",bad,null,401),401);
            String messages=logs.messages();
            for(String secret:new String[]{user.password(),next,wrong,user.authorization(),bad.authorization(),user.authorization().substring(6),bad.authorization().substring(6)})
                assertFalse(messages.contains(secret),"Credentials must never be written to logs");
            assertTrue(messages.contains("ChangePasswordRequest")); assertTrue(messages.contains("RegistrationResponse"));
            assertTrue(messages.contains("Invalid credentials"));
        }
    }
}
