package com.epam.training.infrastructure.web;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RestProfileIntegrationTest extends AbstractRestIntegrationTest {

    @Test
    void traineeProfileAndUpdatePreserveUsernameAndPassword() throws Exception {
        var user = registerTrainee("Emily", "Smith");
        var original = body(call("GET", trainee(user), user, null, 200));

        assertEquals("Emily", original.path("firstName").asText());
        assertEquals("Smith", original.path("lastName").asText());
        assertEquals("2000-05-15", original.path("dateOfBirth").asText());
        assertTrue(original.path("isActive").asBoolean());
        assertEquals(0, original.path("trainers").size());
        assertFalse(original.has("password"));

        var users = context.getBean(UserDao.class);
        var before = users.selectByUsername(user.username()).orElseThrow();

        var updated = body(call("PUT", trainee(user), user, Map.of(
                "firstName", "Emma",
                "lastName", "Johnson",
                "dateOfBirth", "2001-01-01",
                "address", "New address",
                "isActive", false
        ), 200));

        assertEquals(user.username(), updated.path("username").asText());
        assertEquals("Emma", updated.path("firstName").asText());
        assertEquals("Johnson", updated.path("lastName").asText());
        assertEquals("2001-01-01", updated.path("dateOfBirth").asText());
        assertEquals("New address", updated.path("address").asText());
        assertFalse(updated.path("isActive").asBoolean());
        assertFalse(updated.has("password"));

        var after = users.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.userId(), after.userId());
        assertEquals(before.password(), after.password());
        assertEquals(before.tokenVersion() + 1, after.tokenVersion());
        assertFalse(after.active());

        problem(login(user, 401), 401);
        problem(call("GET", trainee(user), user, null, 401), 401);

        var authenticated = reactivateAndLogin(user);

        problem(call("GET", trainee(user), user, null, 401), 401);

        var reactivated = body(call(
                "GET", trainee(authenticated), authenticated, null, 200));

        assertEquals("Emma", reactivated.path("firstName").asText());
        assertEquals("Johnson", reactivated.path("lastName").asText());
        assertTrue(reactivated.path("isActive").asBoolean());

        var stored = users.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.password(), stored.password());
        assertEquals(before.tokenVersion() + 2, stored.tokenVersion());
    }

    @Test
    void trainerProfileAndUpdatePreserveSpecializationAndUsername() throws Exception {
        var user = registerTrainer("Daniel", "Smith", 1L);
        var original = body(call("GET", trainer(user), user, null, 200));

        assertEquals("Daniel", original.path("firstName").asText());
        assertEquals("Cardio", original.path("specialization").path("trainingTypeName").asText());
        assertEquals(0, original.path("trainees").size());
        assertFalse(original.has("password"));

        var users = context.getBean(UserDao.class);
        var before = users.selectByUsername(user.username()).orElseThrow();

        var updated = body(call("PUT", trainer(user), user, Map.of(
                "firstName", "Dan",
                "lastName", "Johnson",
                "isActive", false
        ), 200));

        assertEquals(user.username(), updated.path("username").asText());
        assertEquals("Dan", updated.path("firstName").asText());
        assertEquals("Johnson", updated.path("lastName").asText());
        assertEquals(1L, updated.path("specialization").path("trainingTypeId").asLong());
        assertFalse(updated.path("isActive").asBoolean());
        assertFalse(updated.has("password"));

        var after = users.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.userId(), after.userId());
        assertEquals(before.password(), after.password());
        assertEquals(before.tokenVersion() + 1, after.tokenVersion());
        assertFalse(after.active());

        problem(login(user, 401), 401);
        problem(call("GET", trainer(user), user, null, 401), 401);

        var authenticated = reactivateAndLogin(user);

        problem(call("GET", trainer(user), user, null, 401), 401);

        var reactivated = body(call(
                "GET", trainer(authenticated), authenticated, null, 200));

        assertEquals("Dan", reactivated.path("firstName").asText());
        assertEquals("Johnson", reactivated.path("lastName").asText());
        assertEquals(1L, reactivated.path("specialization").path("trainingTypeId").asLong());
        assertTrue(reactivated.path("isActive").asBoolean());

        var stored = users.selectByUsername(user.username()).orElseThrow();

        assertEquals(before.password(), stored.password());
        assertEquals(before.tokenVersion() + 2, stored.tokenVersion());
    }

    @Test
    void profileUpdatesRequireValidFieldsAndDoNotPartiallyPersist() throws Exception {
        var trainee = registerTrainee("Emily", "Smith");
        var trainer = registerTrainer("Daniel", "Smith", 1L);

        for (var user : new Credentials[]{trainee, trainer}) {
            String path = user == trainee ? trainee(user) : trainer(user);

            problem(call("PUT", path, user,
                    Map.of("firstName", "Changed", "lastName", "Smith"), 400), 400);

            problem(call("PUT", path, user, Map.of(
                    "firstName", " ",
                    "lastName", "Smith",
                    "isActive", true
            ), 400), 400);

            assertEquals(user == trainee ? "Emily" : "Daniel",
                    body(call("GET", path, user, null, 200)).path("firstName").asText());
        }
    }

    @Test
    void profileOwnershipAndRoleEnforcedForEveryMutation() throws Exception {
        var a = registerTrainee("Emily", "Smith");
        var b = registerTrainee("Other", "User");
        var coach = registerTrainer("Daniel", "Smith", 1L);
        var otherCoach = registerTrainer("Other", "Coach", 1L);

        var update = Map.of(
                "firstName", "Changed",
                "lastName", "Name",
                "isActive", true
        );

        for (var outsider : new Credentials[]{b, coach}) {
            problem(call("GET", trainee(a), outsider, null, 403), 403);
            problem(call("PUT", trainee(a), outsider, update, 403), 403);
            problem(call("PATCH", trainee(a) + "/status", outsider,
                    Map.of("isActive", false), 403), 403);
            problem(call("DELETE", trainee(a), outsider, null, 403), 403);
        }

        for (var outsider : new Credentials[]{a, otherCoach}) {
            problem(call("GET", trainer(coach), outsider, null, 403), 403);
            problem(call("PUT", trainer(coach), outsider, update, 403), 403);
            problem(call("PATCH", trainer(coach) + "/status", outsider,
                    Map.of("isActive", false), 403), 403);
        }

        assertEquals(4L, count("users"));

        assertEquals("Emily",
                body(call("GET", trainee(a), a, null, 200)).path("firstName").asText());
    }

    @Test
    void trainerAndTraineeStatusCanChangeAndRepeatReturnsConflict() throws Exception {
        var a = registerTrainee("Emily", "Smith");
        var b = registerTrainer("Daniel", "Smith", 1L);
        var users = context.getBean(UserDao.class);

        for (var user : new Credentials[]{a, b}) {
            String path = user == a ? trainee(user) : trainer(user);
            String status = path + "/status";

            var before = users.selectByUsername(user.username()).orElseThrow();

            problem(call("PATCH", status, user, Map.of(), 400), 400);
            problem(call("PATCH", status, user, Map.of("isActive", true), 409), 409);

            noBody(call("PATCH", status, user, Map.of("isActive", false), 200));

            var deactivated = users.selectByUsername(user.username()).orElseThrow();

            assertFalse(deactivated.active());
            assertEquals(before.tokenVersion() + 1, deactivated.tokenVersion());

            problem(call("GET", path, user, null, 401), 401);
            problem(login(user, 401), 401);
            problem(call("GET", path + "/trainings", user, null, 401), 401);
            problem(call("GET", "/api/training-types", user, null, 401), 401);

            problem(call("PATCH", status, user, Map.of("isActive", false), 401), 401);
            problem(call("PATCH", status, user, Map.of("isActive", true), 401), 401);

            problem(call("PUT", "/api/auth/password", user, Map.of(
                    "currentPassword", user.password(),
                    "newPassword", "AnotherPassword123"
            ), 401), 401);

            var invalid = new Credentials(user.username(), "InvalidPassword");

            problem(reactivate(invalid, 401), 401);

            assertFalse(users.selectByUsername(user.username()).orElseThrow().active());

            var authenticated = reactivateAndLogin(user);
            var reactivated = users.selectByUsername(user.username()).orElseThrow();

            assertTrue(reactivated.active());
            assertEquals(before.tokenVersion() + 2, reactivated.tokenVersion());

            problem(call("GET", path, user, null, 401), 401);

            assertTrue(body(call("GET", path, authenticated, null, 200))
                    .path("isActive").asBoolean());

            problem(call("PATCH", status, authenticated, Map.of("isActive", true), 409), 409);
            problem(reactivate(authenticated, 409), 409);

            assertEquals(before.tokenVersion() + 2,
                    users.selectByUsername(user.username()).orElseThrow().tokenVersion());
        }
    }

    @Test
    void inactiveProfilesCannotBeReactivatedByOtherUsers() throws Exception {
        var trainee = registerTrainee("Emily", "Smith");
        var otherTrainee = registerTrainee("Other", "User");
        var trainer = registerTrainer("Daniel", "Smith", 1L);
        var otherTrainer = registerTrainer("Other", "Coach", 1L);

        var users = context.getBean(UserDao.class);

        String traineeStatus = trainee(trainee) + "/status";
        String trainerStatus = trainer(trainer) + "/status";

        noBody(call("PATCH", traineeStatus, trainee, Map.of("isActive", false), 200));
        noBody(call("PATCH", trainerStatus, trainer, Map.of("isActive", false), 200));

        // Authenticated users cannot reactivate another user's profile.

        problem(call("PATCH", traineeStatus, otherTrainee, Map.of("isActive", true), 403), 403);
        problem(call("PATCH", trainerStatus, otherTrainer, Map.of("isActive", true), 403), 403);

        problem(call("PATCH", traineeStatus, otherTrainer, Map.of("isActive", true), 403), 403);
        problem(call("PATCH", trainerStatus, otherTrainee, Map.of("isActive", true), 403), 403);

        // Inactive users cannot authenticate with their previous JWTs.

        problem(call("PATCH", traineeStatus, trainer, Map.of("isActive", true), 401), 401);
        problem(call("PATCH", trainerStatus, trainee, Map.of("isActive", true), 401), 401);

        // Credentials belonging to another user cannot reactivate the target.

        problem(reactivate(new Credentials(
                trainee.username(), otherTrainee.password()), 401), 401);

        problem(reactivate(new Credentials(
                trainer.username(), otherTrainer.password()), 401), 401);

        assertFalse(users.selectByUsername(trainee.username()).orElseThrow().active());
        assertFalse(users.selectByUsername(trainer.username()).orElseThrow().active());

        var authenticatedTrainee = reactivateAndLogin(trainee);
        var authenticatedTrainer = reactivateAndLogin(trainer);

        problem(call("GET", trainee(trainee), trainee, null, 401), 401);
        problem(call("GET", trainer(trainer), trainer, null, 401), 401);

        call("GET", trainee(authenticatedTrainee), authenticatedTrainee, null, 200);
        call("GET", trainer(authenticatedTrainer), authenticatedTrainer, null, 200);
    }

    @Test
    void inactiveProfilesCannotBeReactivatedThroughProfileUpdate() throws Exception {
        var a = registerTrainee("Emily", "Smith");
        var b = registerTrainer("Daniel", "Smith", 1L);

        var users = context.getBean(UserDao.class);

        for (var user : new Credentials[]{a, b}) {
            String path = user == a ? trainee(user) : trainer(user);

            noBody(call("PATCH", path + "/status", user, Map.of("isActive", false), 200));

            var update = Map.of(
                    "firstName", "Changed",
                    "lastName", "Name",
                    "isActive", true
            );

            problem(call("PUT", path, user, update, 401), 401);

            assertFalse(users.selectByUsername(user.username()).orElseThrow().active());

            var authenticated = reactivateAndLogin(user);

            problem(call("GET", path, user, null, 401), 401);

            var profile = body(call("GET", path, authenticated, null, 200));

            assertEquals(user == a ? "Emily" : "Daniel",
                    profile.path("firstName").asText());

            assertTrue(profile.path("isActive").asBoolean());
        }
    }

    private MvcResult login(Credentials user, int expectedStatus) throws Exception {
        return call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), expectedStatus);
    }

    private MvcResult reactivate(Credentials user, int expectedStatus) throws Exception {
        return call("POST", "/api/auth/reactivate", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), expectedStatus);
    }

    private Credentials reactivateAndLogin(Credentials user) throws Exception {
        noBody(reactivate(user, 200));

        return loginCredentials(user);
    }
}