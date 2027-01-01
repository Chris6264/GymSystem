package com.epam.training.infrastructure.web;
import com.epam.training.support.AbstractRestIntegrationTest;
import com.epam.training.support.LogCapture;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class RestTrainingAssignmentIntegrationTest extends AbstractRestIntegrationTest {
    private Map<String,Object> assignments(Credentials... coaches) { return Map.of("trainers",java.util.Arrays.stream(coaches).map(c->Map.of("username",c.username())).toList()); }
    private List<String> usernames(tools.jackson.databind.JsonNode list) { var result=new ArrayList<String>(); list.forEach(n->result.add(n.path("username").asText())); return result; }
    @Test void unassignedTrainersExcludeInactiveAndAssignedAndProfilesAreBidirectional() throws Exception {
        var user=registerTrainee("Emily","Smith"); var a=registerTrainer("Daniel","Smith",1L); var b=registerTrainer("Robert","Wilson",2L); var inactive=registerTrainer("Inactive","Coach",3L);
        noBody(call("PATCH",trainer(inactive)+"/status",inactive,Map.of("isActive",false),200));
        assertEquals(Set.of(a.username(),b.username()),Set.copyOf(usernames(body(call("GET",trainee(user)+"/unassigned-trainers",user,null,200)))));
        var result=body(call("PUT",trainee(user)+"/trainers",user,assignments(a,b),200)); assertEquals(2,result.size()); assertFalse(result.get(0).has("password")); assertEquals(2L,count("trainee_trainers"));
        assertEquals(0,body(call("GET",trainee(user)+"/unassigned-trainers",user,null,200)).size());
        assertEquals(Set.of(a.username(),b.username()),Set.copyOf(usernames(body(call("GET",trainee(user),user,null,200)).path("trainers"))));
        assertEquals(List.of(user.username()),usernames(body(call("GET",trainer(a),a,null,200)).path("trainees")));
        assertEquals(List.of(b.username()),usernames(body(call("PUT",trainee(user)+"/trainers",user,assignments(b),200)))); assertEquals(1L,count("trainee_trainers"));
        assertEquals(0,body(call("GET",trainer(a),a,null,200)).path("trainees").size());
        assertEquals(List.of(a.username()),usernames(body(call("GET",trainee(user)+"/unassigned-trainers",user,null,200))));
        assertEquals(0,body(call("PUT",trainee(user)+"/trainers",user,assignments(),200)).size()); assertEquals(0L,count("trainee_trainers"));
    }
    @Test void assignmentValidationUnknownTrainerAndRollback() throws Exception {
        var user=registerTrainee("Emily","Smith"); var coach=registerTrainer("Daniel","Smith",1L); var other=registerTrainer("Other","Coach",1L); String path=trainee(user)+"/trainers";
        call("PUT",path,user,assignments(coach),200);
        problem(call("PUT",path,user,Map.of(),400),400);
        problem(call("PUT",path,user,"{\"trainers\":[null]}",400),400);
        problem(call("PUT",path,user,Map.of("trainers",List.of(Map.of("username"," "))),400),400);
        problem(call("PUT",path,user,Map.of("trainers",List.of(Map.of("username",other.username()),Map.of("username","Missing.Trainer"))),404),404);
        assertEquals(List.of(coach.username()),usernames(body(call("GET",trainee(user),user,null,200)).path("trainers"))); assertEquals(1L,count("trainee_trainers"));
        assertEquals(1,body(call("PUT",path,user,assignments(coach,coach),200)).size()); assertEquals(1L,count("trainee_trainers"));
    }
    @Test void assignmentAndSearchEndpointsRejectNonOwners() throws Exception {
        var user=registerTrainee("Emily","Smith"); var outsider=registerTrainee("Other","User"); var coach=registerTrainer("Daniel","Smith",1L); var otherCoach=registerTrainer("Other","Coach",1L);
        for(var wrong:new Credentials[]{outsider,coach}) {
            problem(call("GET",trainee(user)+"/unassigned-trainers",wrong,null,403),403);
            problem(call("PUT",trainee(user)+"/trainers",wrong,assignments(coach),403),403);
            problem(call("GET",trainee(user)+"/trainings",wrong,null,403),403);
        }
        for(var wrong:new Credentials[]{user,otherCoach}) problem(call("GET",trainer(coach)+"/trainings",wrong,null,403),403);
        assertEquals(0L,count("trainee_trainers"));
    }
    @Test void createTrainingAndBothListsApplyFiltersAndDurationConversion() throws Exception {
        var user=registerTrainee("Emily","Smith"); var other=registerTrainee("Alice","Brown"); var coach=registerTrainer("Daniel","Smith",1L); var coach2=registerTrainer("Robert","Wilson",2L);
        noBody(call("POST","/api/trainings",coach,training(user,coach,"Morning Cardio","2026-12-14",60),200));
        noBody(call("POST","/api/trainings",coach,training(user,coach,"Older Cardio","2026-12-01",45),200));
        noBody(call("POST","/api/trainings",coach2,training(user,coach2,"Strength Session","2026-12-10",90),200));
        noBody(call("POST","/api/trainings",coach,training(other,coach,"Other trainee","2026-12-14",30),200));
        var all=body(call("GET",trainee(user)+"/trainings",user,null,200)); assertEquals(3,all.size());
        assertEquals("Morning Cardio",all.get(0).path("trainingName").asText()); assertEquals("Strength Session",all.get(1).path("trainingName").asText());
        assertEquals("Older Cardio",all.get(2).path("trainingName").asText()); assertEquals(60L,all.get(0).path("trainingDuration").asLong()); assertEquals("Cardio",all.get(0).path("trainingType").asText());
        assertEquals("Daniel Smith",all.get(0).path("trainerName").asText()); assertFalse(all.get(0).has("traineeName"));
        String filters="?fromDate=2026-12-14&toDate=2026-12-14&trainerName=dAnIeL&trainingTypeId=1";
        var filtered=body(call("GET",trainee(user)+"/trainings"+filters,user,null,200)); assertEquals(1,filtered.size()); assertEquals("Morning Cardio",filtered.get(0).path("trainingName").asText());
        var coachList=body(call("GET",trainer(coach)+"/trainings?fromDate=2026-12-14&toDate=2026-12-14&traineeName=eMiLy",coach,null,200));
        assertEquals(1,coachList.size()); assertEquals("Emily Smith",coachList.get(0).path("traineeName").asText()); assertFalse(coachList.get(0).has("trainerName"));
        assertEquals(3600L,jdbcTemplate.queryForObject("SELECT training_duration FROM trainings WHERE training_name=?",Long.class,"Morning Cardio"));
        assertEquals(0,body(call("GET",trainee(user)+"/trainings?trainerName=NotFound",user,null,200)).size());
    }
    @Test void invalidTrainingPayloadsAndWrongTrainerDoNotPersist() throws Exception {
        var user=registerTrainee("Emily","Smith"); var coach=registerTrainer("Daniel","Smith",1L); var other=registerTrainer("Robert","Wilson",2L);
        var valid=training(user,coach,"Cardio","2026-12-14",60);
        problem(call("POST","/api/trainings",user,valid,403),403); problem(call("POST","/api/trainings",other,valid,403),403);
        var invalid=new HashMap<>(valid); invalid.put("traineeUsername","Missing.Trainee"); problem(call("POST","/api/trainings",coach,invalid,404),404);
        for(var value:List.of(0L,-1L,Long.MAX_VALUE)) { invalid=new HashMap<>(valid); invalid.put("trainingDuration",value); problem(call("POST","/api/trainings",coach,invalid,400),400); }
        invalid=new HashMap<>(valid); invalid.put("trainingName"," "); problem(call("POST","/api/trainings",coach,invalid,400),400);
        invalid=new HashMap<>(valid); invalid.remove("trainingDate"); problem(call("POST","/api/trainings",coach,invalid,400),400);
        assertEquals(0L,count("trainings"));
    }
    @Test void invalidTrainingSearchFiltersReturn400() throws Exception {
        var user=registerTrainee("Emily","Smith"); var coach=registerTrainer("Daniel","Smith",1L);
        for(String query:List.of("fromDate=2026-12-15&toDate=2026-12-01","fromDate=bad-date")) {
            problem(call("GET",trainee(user)+"/trainings?"+query,user,null,400),400); problem(call("GET",trainer(coach)+"/trainings?"+query,coach,null,400),400);
        }
        problem(call("GET",trainee(user)+"/trainings?trainingTypeId=0",user,null,400),400);
        problem(call("GET",trainee(user)+"/trainings?trainingTypeId=abc",user,null,400),400);
        problem(call("GET",trainer(coach)+"/trainings?traineeName=%20",coach,null,400),400);
    }
    @Test void deleteTraineeCascadesUserTrainingsAssignmentsButPreservesOtherProfiles() throws Exception {
        var target=registerTrainee("Cascade","Target"); var survivor=registerTrainee("Other","Trainee"); var a=registerTrainer("Daniel","Smith",1L); var b=registerTrainer("Robert","Wilson",2L);
        call("PUT",trainee(target)+"/trainers",target,assignments(a,b),200); call("PUT",trainee(survivor)+"/trainers",survivor,assignments(a),200);
        call("POST","/api/trainings",a,training(target,a,"Target one","2026-12-14",60),200); call("POST","/api/trainings",b,training(target,b,"Target two","2026-12-14",45),200);
        call("POST","/api/trainings",a,training(survivor,a,"Surviving session","2026-12-14",30),200);
        long uid=jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE user_name=?",Long.class,target.username());
        long tid=jdbcTemplate.queryForObject("SELECT trainee_id FROM trainees WHERE user_id=?",Long.class,uid);
        assertEquals(2L,jdbcTemplate.queryForObject("SELECT count(*) FROM trainings WHERE trainee_id=?",Long.class,tid));
        assertEquals(2L,jdbcTemplate.queryForObject("SELECT count(*) FROM trainee_trainers WHERE trainee_id=?",Long.class,tid));
        noBody(call("DELETE",trainee(target),target,null,200));
        assertEquals(0L,jdbcTemplate.queryForObject("SELECT count(*) FROM users WHERE user_id=?",Long.class,uid));
        assertEquals(0L,jdbcTemplate.queryForObject("SELECT count(*) FROM trainees WHERE trainee_id=?",Long.class,tid));
        assertEquals(0L,jdbcTemplate.queryForObject("SELECT count(*) FROM trainings WHERE trainee_id=?",Long.class,tid));
        assertEquals(0L,jdbcTemplate.queryForObject("SELECT count(*) FROM trainee_trainers WHERE trainee_id=?",Long.class,tid));
        assertEquals(3L,count("users")); assertEquals(1L,count("trainees")); assertEquals(2L,count("trainers")); assertEquals(1L,count("trainings")); assertEquals(1L,count("trainee_trainers")); assertEquals(3L,count("training_types"));
        problem(call("GET","/api/auth/login",target,null,401),401);
        var preserved=body(call("GET",trainer(a)+"/trainings",a,null,200)); assertEquals(1,preserved.size()); assertEquals("Surviving session",preserved.get(0).path("trainingName").asText());
        assertEquals(List.of(survivor.username()),usernames(body(call("GET",trainer(a),a,null,200)).path("trainees")));
    }
    @Test void requestAndResponseSummariesCorrelateWithSameId() throws Exception {
        var user=registerTrainee("Emily","Smith"); var coach=registerTrainer("Daniel","Smith",1L);
        try(var logs=new LogCapture(Logger.ROOT_LOGGER_NAME)) {
            var response=call("PUT",trainee(user)+"/trainers",user,assignments(coach),200); String id=response.getResponse().getHeader("X-Transaction-Id");
            assertTrue(logs.messages().contains("Trainer count: 1")); assertTrue(logs.messages().contains("Collection size: 1"));
            var events=logs.events().stream().filter(e->e.getLoggerName().endsWith("RequestLoggingFilter")||e.getLoggerName().endsWith("HttpBodyLoggingAdvice")||e.getLoggerName().equals("org.hibernate.SQL")).toList();
            assertTrue(events.size()>=4); assertTrue(events.stream().allMatch(e->id.equals(e.getMDCPropertyMap().get("transactionId"))));
            assertTrue(events.stream().anyMatch(e->e.getLoggerName().equals("org.hibernate.SQL")));
        }
    }
}
