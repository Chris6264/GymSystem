package com.epam.training.infrastructure.web;

import com.epam.training.support.AbstractRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = {
        "gym.security.cors.allowed-origins=https://frontend.example.com"
})
class CorsIntegrationTest extends AbstractRestIntegrationTest {

    private static final String ALLOWED_ORIGIN = "https://frontend.example.com";
    private static final String UNTRUSTED_ORIGIN = "https://untrusted.example.com";

    private String loginToken(Credentials user) throws Exception {
        var response = call("POST", "/api/auth/login", null, Map.of(
                "username", user.username(),
                "password", user.password()
        ), 200);

        return body(response).path("accessToken").asText();
    }

    @ParameterizedTest
    @CsvSource({
            "GET, /api/trainees/John.Smith",
            "POST, /api/auth/login",
            "POST, /api/auth/logout",
            "PUT, /api/auth/password",
            "PATCH, /api/trainers/Jane.Smith/status",
            "DELETE, /api/trainees/John.Smith"
    })
    void shouldAllowPreflightWithoutAuthentication(String method, String path) throws Exception {
        mvc.perform(options(path)
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString(method)))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("Authorization")))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, containsString("Content-Type")))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600"))
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void shouldRejectPreflightFromUntrustedOrigin() throws Exception {
        mvc.perform(options("/api/training-types")
                        .header(HttpHeaders.ORIGIN, UNTRUSTED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldRejectPreflightWithUnsupportedMethod() throws Exception {
        mvc.perform(options("/api/training-types")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "TRACE"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldRejectPreflightWithUnsupportedHeader() throws Exception {
        mvc.perform(options("/api/training-types")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                "X-Untrusted-Header"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldAllowPublicLoginFromTrustedOrigin() throws Exception {
        var user = registerTrainee("John", "Smith");

        var result = mvc.perform(post("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "username", user.username(),
                                "password", user.password()
                        ))))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,
                        containsString("X-Transaction-Id")))
                .andReturn();

        assertFalse(body(result).path("accessToken").asText().isBlank());
        assertEquals("Bearer", body(result).path("tokenType").asText());
    }

    @Test
    void shouldRequireJwtForProtectedCrossOriginRequests() throws Exception {
        mvc.perform(get("/api/training-types")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(
                        HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")));
    }

    @Test
    void shouldAllowAuthenticatedRequestFromTrustedOrigin() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        mvc.perform(get(trainee(user))
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().exists("X-Transaction-Id"))
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void shouldRejectInvalidJwtFromTrustedOrigin() throws Exception {
        mvc.perform(get("/api/training-types")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(header().string(
                        HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
    }

    @Test
    void shouldRejectUntrustedOriginEvenWithValidJwt() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        mvc.perform(get(trainee(user))
                        .header(HttpHeaders.ORIGIN, UNTRUSTED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldAllowLogoutFromTrustedOriginAndRejectRevokedToken() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        mvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN))
                .andExpect(content().string(""));

        mvc.perform(get(trainee(user))
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN));

        assertEquals(1L, count("revoked_tokens"));
    }

    @Test
    void shouldPreserveNormalRequestsWithoutOriginHeader() throws Exception {
        var user = registerTrainee("John", "Smith");
        String token = loginToken(user);

        mvc.perform(get(trainee(user))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldNotEnableCorsForDocumentationEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void shouldNotAllowUnauthenticatedOptionsRequestsWithoutPreflightHeaders() throws Exception {
        mvc.perform(options("/api/training-types"))
                .andExpect(status().isUnauthorized());
    }
}