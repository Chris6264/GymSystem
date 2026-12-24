package com.epam.training.infrastructure.config;

import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.infrastructure.security.BruteForceAuthenticationManager;
import com.epam.training.infrastructure.security.GymJwtAuthenticationConverter;
import com.epam.training.infrastructure.security.GymUserDetailsService;
import com.epam.training.infrastructure.web.security.SecurityExceptionHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.transaction.PlatformTransactionManager;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    private static final int BCRYPT_STRENGTH = 12;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_STRENGTH) {
            @Override
            protected boolean matchesNonNull(String rawPassword, String encodedPassword) {
                if (rawPassword.isBlank() || rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) return false;

                return super.matchesNonNull(rawPassword, encodedPassword);
            }
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, BCryptPasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    @Order(1)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain actuatorSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/actuator", "/actuator/**")
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(EndpointRequest.to("health", "info", "metrics", "prometheus"), EndpointRequest.toLinks()).permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.NOT_FOUND))
                        .accessDeniedHandler((request, response, exception) -> response.setStatus(HttpStatus.NOT_FOUND.value())));

        return http.build();
    }

    @Bean
    @Order(2)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityExceptionHandler exceptionHandler,
            JwtDecoder jwtDecoder,
            GymJwtAuthenticationConverter converter,
            @Qualifier("apiCorsConfigurationSource") CorsConfigurationSource corsConfigurationSource) throws Exception {

        http.cors(cors -> cors.configurationSource(corsConfigurationSource));

        configureStatelessSecurity(http, exceptionHandler);
        configureBearerSecurity(http, jwtDecoder, converter, exceptionHandler);

        http.authorizeHttpRequests(requests -> requests
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.POST,
                        "/api/trainees",
                        "/api/trainers",
                        "/api/auth/login",
                        "/api/auth/reactivate").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/v3/api-docs.yaml",
                        "/webjars/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll());

        return http.build();
    }

    private void configureStatelessSecurity(HttpSecurity http, SecurityExceptionHandler exceptionHandler) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(exceptionHandler::commenceBearer)
                        .accessDeniedHandler(exceptionHandler));
    }

    @Bean
    @Primary
    public AuthenticationManager loginAuthenticationManager(DaoAuthenticationProvider authenticationProvider, LoginAttemptUseCase loginAttemptUseCase, PlatformTransactionManager transactionManager) {
        return new BruteForceAuthenticationManager(new ProviderManager(authenticationProvider), loginAttemptUseCase, transactionManager);
    }

    @Bean
    public AuthenticationManager statusAuthenticationManager(GymUserDetailsService userDetailsService, BCryptPasswordEncoder passwordEncoder, LoginAttemptUseCase loginAttemptUseCase, PlatformTransactionManager transactionManager) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService::loadUserForStatusChange);

        provider.setPasswordEncoder(passwordEncoder);

        return new BruteForceAuthenticationManager(new ProviderManager(provider), loginAttemptUseCase, transactionManager);
    }

    private void configureBearerSecurity(HttpSecurity http, JwtDecoder jwtDecoder, GymJwtAuthenticationConverter converter, SecurityExceptionHandler exceptionHandler) {
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(jwtDecoder);

        provider.setJwtAuthenticationConverter(converter);

        AuthenticationManager jwtAuthenticationManager = new ProviderManager(provider);

        http.oauth2ResourceServer(oauth2 -> oauth2
                .authenticationManagerResolver(request -> jwtAuthenticationManager)
                .authenticationEntryPoint(exceptionHandler::commenceBearer)
                .accessDeniedHandler(exceptionHandler));
    }
}