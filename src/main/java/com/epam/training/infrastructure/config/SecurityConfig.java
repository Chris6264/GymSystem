package com.epam.training.infrastructure.config;

import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.infrastructure.security.BruteForceAuthenticationManager;
import com.epam.training.infrastructure.security.GymUserDetailsService;
import com.epam.training.infrastructure.web.security.SecurityExceptionHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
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
    public SecurityFilterChain statusSecurityFilterChain(HttpSecurity http,
                                                         GymUserDetailsService userDetailsService,
                                                         BCryptPasswordEncoder passwordEncoder,
                                                         SecurityExceptionHandler exceptionHandler,
                                                         LoginAttemptUseCase loginAttemptUseCase,
                                                         PlatformTransactionManager transactionManager) throws Exception {

        PathPatternRequestMatcher.Builder matcher = PathPatternRequestMatcher.withDefaults();

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService::loadUserForStatusChange);

        provider.setPasswordEncoder(passwordEncoder);

        http.securityMatcher(new OrRequestMatcher(
                matcher.matcher(HttpMethod.PATCH, "/api/trainees/{username}/status"),
                matcher.matcher(HttpMethod.PATCH, "/api/trainers/{username}/status")
        ));

        configureBasicSecurity(http, provider, exceptionHandler, loginAttemptUseCase, transactionManager);

        http.authorizeHttpRequests(requests -> requests.anyRequest().authenticated());

        return http.build();
    }

    @Bean
    @Order(3)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DaoAuthenticationProvider authenticationProvider,
                                                   SecurityExceptionHandler exceptionHandler,
                                                   LoginAttemptUseCase loginAttemptUseCase,
                                                   PlatformTransactionManager transactionManager) throws Exception {

        configureBasicSecurity(http, authenticationProvider, exceptionHandler, loginAttemptUseCase, transactionManager);

        http.authorizeHttpRequests(requests -> requests
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/trainees", "/api/trainers").permitAll()
                .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml", "/webjars/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll());

        return http.build();
    }

    private void configureBasicSecurity(HttpSecurity http,
                                        DaoAuthenticationProvider provider,
                                        SecurityExceptionHandler exceptionHandler,
                                        LoginAttemptUseCase loginAttemptUseCase,
                                        PlatformTransactionManager transactionManager) throws Exception {

        var authenticationManager = new BruteForceAuthenticationManager(
                new ProviderManager(provider),
                loginAttemptUseCase,
                transactionManager
        );

        http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationManager(authenticationManager)
                .httpBasic(basic -> basic.authenticationEntryPoint(exceptionHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(exceptionHandler)
                        .accessDeniedHandler(exceptionHandler));
    }
}