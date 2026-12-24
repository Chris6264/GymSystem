package com.epam.training.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.ServletRequestPathUtils;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CorsConfigTest {

    private static final String ALLOWED_ORIGIN = "http://localhost:3000";

    private final CorsConfig corsConfig = new CorsConfig();

    private UrlBasedCorsConfigurationSource source() {
        return corsConfig.apiCorsConfigurationSource(
                new CorsProperties(List.of(ALLOWED_ORIGIN)));
    }

    private CorsConfiguration configurationFor(String path) {
        var request = new MockHttpServletRequest("GET", path);

        ServletRequestPathUtils.parseAndCache(request);

        return source().getCorsConfiguration(request);
    }

    @Test
    void shouldConfigureExplicitAllowedOrigins() {
        var configuration = configurationFor("/api/trainees");

        assertNotNull(configuration);
        assertEquals(List.of(ALLOWED_ORIGIN), configuration.getAllowedOrigins());
        assertNull(configuration.getAllowedOriginPatterns());
    }

    @Test
    void shouldConfigureAllowedHttpMethods() {
        var configuration = configurationFor("/api/trainings");

        assertNotNull(configuration);

        assertEquals(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE"
        ), configuration.getAllowedMethods());
    }

    @Test
    void shouldConfigureAllowedHeaders() {
        var configuration = configurationFor("/api/auth/login");

        assertNotNull(configuration);

        assertEquals(List.of(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT
        ), configuration.getAllowedHeaders());
    }

    @Test
    void shouldExposeRequiredResponseHeaders() {
        var configuration = configurationFor("/api/auth/logout");

        assertNotNull(configuration);

        assertEquals(List.of(
                "X-Transaction-Id",
                HttpHeaders.WWW_AUTHENTICATE
        ), configuration.getExposedHeaders());
    }

    @Test
    void shouldDisableCredentialsAndConfigurePreflightCache() {
        var configuration = configurationFor("/api/trainers");

        assertNotNull(configuration);
        assertEquals(Boolean.FALSE, configuration.getAllowCredentials());
        assertEquals(Long.valueOf(3600L), configuration.getMaxAge());
    }

    @Test
    void shouldAcceptConfiguredOrigin() {
        var configuration = configurationFor("/api/trainers");

        assertNotNull(configuration);
        assertEquals(ALLOWED_ORIGIN, configuration.checkOrigin(ALLOWED_ORIGIN));
    }

    @Test
    void shouldRejectUnconfiguredOrigin() {
        var configuration = configurationFor("/api/trainers");

        assertNotNull(configuration);
        assertNull(configuration.checkOrigin("https://untrusted.example.com"));
    }

    @Test
    void shouldRejectUnsupportedHttpMethods() {
        var configuration = configurationFor("/api/trainers");

        assertNotNull(configuration);
        assertNull(configuration.checkHttpMethod(HttpMethod.TRACE));
    }

    @Test
    void shouldRejectUnsupportedHeaders() {
        var configuration = configurationFor("/api/trainers");

        assertNotNull(configuration);
        assertNull(configuration.checkHeaders(List.of("X-Untrusted-Header")));
    }

    @Test
    void shouldRestrictCorsConfigurationToApiEndpoints() {
        assertNotNull(configurationFor("/api/trainees"));
        assertNotNull(configurationFor("/api/auth/login"));
        assertNotNull(configurationFor("/api/auth/logout"));

        assertNull(configurationFor("/actuator/health"));
        assertNull(configurationFor("/actuator/prometheus"));
        assertNull(configurationFor("/swagger-ui/index.html"));
        assertNull(configurationFor("/v3/api-docs"));
        assertNull(configurationFor("/"));
    }

    @Test
    void shouldRejectCrossOriginRequestsWhenNoOriginsAreConfigured() {
        var source = corsConfig.apiCorsConfigurationSource(
                new CorsProperties(List.of()));

        var request = new MockHttpServletRequest("GET", "/api/trainees");

        ServletRequestPathUtils.parseAndCache(request);

        var configuration = source.getCorsConfiguration(request);

        assertNotNull(configuration);
        assertNull(configuration.checkOrigin(ALLOWED_ORIGIN));
    }
}