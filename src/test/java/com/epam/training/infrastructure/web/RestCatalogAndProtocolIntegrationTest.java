package com.epam.training.infrastructure.web;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class RestCatalogAndProtocolIntegrationTest extends AbstractRestIntegrationTest {
    @Test void catalogIsConstantOrderedAndAvailableToBothRoles() throws Exception {
        var trainee=registerTrainee("Emily","Smith"); var trainer=registerTrainer("Daniel","Smith",1L);
        var result=call("GET","/api/training-types",trainee,null,200); var catalog=body(result);
        assertEquals(3,catalog.size()); assertEquals("no-store",result.getResponse().getHeader("Cache-Control"));
        for(int i=0;i<3;i++) { assertEquals(i+1,catalog.get(i).path("trainingTypeId").asInt()); assertEquals(List.of("Cardio","Strength","Yoga").get(i),catalog.get(i).path("trainingTypeName").asText()); }
        assertEquals(catalog,body(call("GET","/api/training-types",trainer,null,200)));
        var unsupported=call("POST","/api/training-types",trainer,null,405); problem(unsupported,405); assertTrue(unsupported.getResponse().getHeader("Allow").contains("GET"));
    }
    @Test void allFifteenProtectedEndpointsRejectMissingCredentials() throws Exception {
        var p="/api/trainees/Test.User"; var t="/api/trainers/Test.Coach";
        record Endpoint(String method,String path,Object body) {}
        var update=Map.of("firstName","Test","lastName","User","isActive",true);
        for(var endpoint:List.of(new Endpoint("GET","/api/auth/login",null),new Endpoint("PUT", "/api/auth/password", Map.of("currentPassword", "CurrentPass123", "newPassword", "NewPass123")),
                new Endpoint("GET",p,null),new Endpoint("PUT",p,update),new Endpoint("DELETE",p,null),new Endpoint("PATCH",p+"/status",Map.of("isActive",false)),
                new Endpoint("GET",p+"/unassigned-trainers",null),new Endpoint("PUT",p+"/trainers",Map.of("trainers",List.of())),new Endpoint("GET",p+"/trainings",null),
                new Endpoint("GET",t,null),new Endpoint("PUT",t,update),new Endpoint("PATCH",t+"/status",Map.of("isActive",false)),new Endpoint("GET",t+"/trainings",null),
                new Endpoint("POST","/api/trainings",Map.of("traineeUsername","Test.User","trainerUsername","Test.Coach","trainingName","Cardio","trainingDate","2026-12-14","trainingDuration",60)),new Endpoint("GET","/api/training-types",null))) {
            var result=call(endpoint.method(),endpoint.path(),null,endpoint.body(),401); problem(result,401); assertNotNull(result.getResponse().getHeader("WWW-Authenticate"));
        }
    }

    @Test
    void unknownApiPathAndUnsupportedMethodAreHandled() throws Exception {
        problem(call("GET", "/api/unknown-endpoint", null, null, 401), 401);
        problem(call("POST", "/api/training-types", null, null, 401), 401);
        var user = registerTrainee("Emily", "Smith");
        problem(call("GET", "/api/unknown-endpoint", user, null, 404), 404);
        var unsupported = call("POST", "/api/training-types", user, null, 405);
        problem(unsupported, 405);
        assertTrue(unsupported.getResponse().getHeader("Allow").contains("GET"));
    }

    @Test void transactionIdsDifferAcrossSuccessAndErrors() throws Exception {
        var user=registerTrainee("Emily","Smith");
        var success=call("GET","/api/training-types",user,null,200); var error=call("GET","/api/training-types",null,null,401);
        assertNotEquals(success.getResponse().getHeader("X-Transaction-Id"),error.getResponse().getHeader("X-Transaction-Id"));
    }
}
