package com.epam.training.workload.infrastructure.web;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:workload_rest_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkloadRestIntegrationTest {

    private static final String UPDATE_PATH = "/api/workloads";
    private static final String QUERY_PATH = "/api/trainers/{username}/workload";
    private static final String USERNAME = "Jane.Smith";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.update("DELETE FROM monthly_workloads");
        jdbcTemplate.update("DELETE FROM trainer_workloads");
    }

    private MockHttpServletRequestBuilder authenticatedPost() {
        return post(UPDATE_PATH)
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("SCOPE_workload.write")));
    }

    private MockHttpServletRequestBuilder authenticatedGet(String username) {
        return get(QUERY_PATH, username)
                .with(jwt().authorities(
                        new SimpleGrantedAuthority("SCOPE_workload.read")));
    }

    private JSONObject request(String username, String date, long duration, String action) {
        return new JSONObject()
                .put("trainerUsername", username)
                .put("trainerFirstName", "Jane")
                .put("trainerLastName", "Smith")
                .put("isActive", true)
                .put("trainingDate", date)
                .put("trainingDuration", duration)
                .put("actionType", action);
    }

    private JSONObject request(long duration, String action) {
        return request(USERNAME, "2026-12-15", duration, action);
    }

    private void update(JSONObject request, int expectedStatus) throws Exception {
        mockMvc.perform(authenticatedPost()
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.toString()))
                .andExpect(status().is(expectedStatus));
    }

    private void assertWorkload(String username, int year, int month, long duration)
            throws Exception {

        mockMvc.perform(authenticatedGet(username)
                        .param("year", String.valueOf(year))
                        .param("month", String.valueOf(month)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.trainerUsername").value(username))
                .andExpect(jsonPath("$.year").value(year))
                .andExpect(jsonPath("$.month").value(month))
                .andExpect(jsonPath("$.trainingSummaryDuration").value(duration));
    }

    @Test
    void shouldCreateInitialWorkload() throws Exception {
        mockMvc.perform(authenticatedPost()
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(60, "ADD").toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        assertWorkload(USERNAME, 2026, 12, 60);
    }

    @Test
    void shouldAccumulateMultipleTrainings() throws Exception {
        update(request(60, "ADD"), 200);
        update(request(90, "ADD"), 200);
        update(request(30, "ADD"), 200);

        assertWorkload(USERNAME, 2026, 12, 180);

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));

        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM monthly_workloads", Long.class));
    }

    @Test
    void shouldSubtractDeletedTraining() throws Exception {
        update(request(120, "ADD"), 200);
        update(request(60, "DELETE"), 200);

        assertWorkload(USERNAME, 2026, 12, 60);
    }

    @Test
    void shouldPreserveZeroWorkloadAfterDeletingAllMinutes() throws Exception {
        update(request(60, "ADD"), 200);
        update(request(60, "DELETE"), 200);

        assertWorkload(USERNAME, 2026, 12, 0);
    }

    @Test
    void shouldMaintainIndependentMonthlyAndYearlyWorkloads() throws Exception {
        update(request(USERNAME, "2026-11-15", 45, "ADD"), 200);
        update(request(USERNAME, "2026-12-15", 60, "ADD"), 200);
        update(request(USERNAME, "2027-12-15", 90, "ADD"), 200);

        assertWorkload(USERNAME, 2026, 11, 45);
        assertWorkload(USERNAME, 2026, 12, 60);
        assertWorkload(USERNAME, 2027, 12, 90);
    }

    @Test
    void shouldMaintainIndependentTrainerWorkloads() throws Exception {
        update(request(USERNAME, "2026-12-15", 60, "ADD"), 200);

        update(request("John.Smith", "2026-12-15", 90, "ADD")
                .put("trainerFirstName", "John"), 200);

        assertWorkload(USERNAME, 2026, 12, 60);
        assertWorkload("John.Smith", 2026, 12, 90);
    }

    @Test
    void shouldReturnZeroForMonthWithoutTrainings() throws Exception {
        update(request(60, "ADD"), 200);

        assertWorkload(USERNAME, 2026, 11, 0);
    }

    @Test
    void shouldReturn404ForUnknownTrainer() throws Exception {
        mockMvc.perform(authenticatedGet("Unknown.Trainer")
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Trainer workload not found"));
    }

    @Test
    void shouldRejectDeletingMoreThanAvailableWorkload() throws Exception {
        update(request(60, "ADD"), 200);
        update(request(120, "DELETE"), 409);

        assertWorkload(USERNAME, 2026, 12, 60);
    }

    @Test
    void shouldRejectDeletingWorkloadFromUnknownTrainer() throws Exception {
        update(request(60, "DELETE"), 409);

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -60})
    void shouldRejectInvalidDuration(long duration) throws Exception {
        mockMvc.perform(authenticatedPost()
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(duration, "ADD").toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.trainingDuration").exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "trainerUsername",
            "trainerFirstName",
            "trainerLastName",
            "isActive",
            "trainingDate",
            "trainingDuration",
            "actionType"
    })
    void shouldRejectMissingRequiredFields(String field) throws Exception {
        var request = request(60, "ADD");
        request.remove(field);

        update(request, 400);

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM trainer_workloads", Long.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "trainerUsername", "trainerFirstName", "trainerLastName"
    })
    void shouldRejectBlankTrainerInformation(String field) throws Exception {
        update(request(60, "ADD").put(field, " "), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "trainerUsername", "trainerFirstName", "trainerLastName"
    })
    void shouldRejectTrainerInformationExceedingMaximumLength(String field)
            throws Exception {

        update(request(60, "ADD").put(field, "A".repeat(101)), 400);
    }

    @Test
    void shouldRejectInvalidTrainingDate() throws Exception {
        update(request(60, "ADD").put("trainingDate", "2026-02-30"), 400);
    }

    @Test
    void shouldRejectUnknownAction() throws Exception {
        update(request(60, "ADD").put("actionType", "UPDATE"), 400);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 13})
    void shouldRejectInvalidMonth(int month) throws Exception {
        mockMvc.perform(authenticatedGet(USERNAME)
                        .param("year", "2026")
                        .param("month", String.valueOf(month)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldRejectInvalidYear() throws Exception {
        mockMvc.perform(authenticatedGet(USERNAME)
                        .param("year", "1000000000")
                        .param("month", "12"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMissingQueryParameters() throws Exception {
        mockMvc.perform(authenticatedGet(USERNAME))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectNonNumericQueryParameters() throws Exception {
        mockMvc.perform(authenticatedGet(USERNAME)
                        .param("year", "invalid")
                        .param("month", "December"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectMalformedJsonWithoutExposingRequestBody() throws Exception {
        mockMvc.perform(authenticatedPost()
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsername\":\"SECRET_TEST_VALUE\""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(
                        not(containsString("SECRET_TEST_VALUE"))));
    }

    @Test
    void shouldAcceptInactiveTrainerForHistoricalWorkload() throws Exception {
        update(request(60, "ADD").put("isActive", false), 200);

        assertWorkload(USERNAME, 2026, 12, 60);
    }
}