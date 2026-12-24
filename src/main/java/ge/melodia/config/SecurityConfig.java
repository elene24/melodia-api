/*
 * SecurityConfig.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Spring Security configuration of the REST API.
 */
package ge.melodia.config;

import ge.melodia.security.RestAccessDeniedHandler;
import ge.melodia.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration
        .EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Replaces Spring Boot's default security setup.
 *
 * <ul>
 *   <li>Authentication: HTTP Basic, checked against the users stored in
 *       the database (see {@code DatabaseUserDetailsService}).</li>
 *   <li>Stateless: no HTTP session and no login form. The client sends
 *       its credentials with every request, so there is nothing to log
 *       out of on the server.</li>
 *   <li>CSRF is disabled: CSRF attacks abuse cookies a browser sends
 *       automatically, and this API uses no session cookie.</li>
 *   <li>Reading the catalog and the Swagger UI are public; changing
 *       data needs a login, and changing the catalog or managing users
 *       needs the ADMIN role.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] CATALOG = {"/api/songs/**",
        "/api/artists/**", "/api/albums/**", "/api/genres/**"};

    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    /**
     * Hashes passwords with BCrypt. Each hash contains a random salt, so
     * two users with the same password get different hashes.
     *
     * @return the password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Defines which requests need a login and how users log in.
     * Rules are checked from top to bottom; the first match wins.
     *
     * @param http Spring Security's configuration builder
     * @return the security filter chain
     * @throws Exception if the configuration is invalid
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(basic -> basic
                .authenticationEntryPoint(authenticationEntryPoint))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler))
            .authorizeHttpRequests(auth -> auth
                // Swagger UI, API docs and error responses
                .requestMatchers("/", "/swagger-ui.html", "/swagger-ui/**",
                        "/v3/api-docs/**", "/error").permitAll()
                // creating an account
                .requestMatchers(HttpMethod.POST, "/api/auth/register")
                        .permitAll()
                // the logged-in user's own data
                .requestMatchers("/api/profile/**").authenticated()
                // user management
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                // reading the catalog, playlists and images
                .requestMatchers(HttpMethod.GET, CATALOG).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/playlists/**",
                        "/media/**").permitAll()
                // any logged-in user may count a play
                .requestMatchers(HttpMethod.POST, "/api/songs/*/play")
                        .authenticated()
                // playlist owners (checked in PlaylistService) or admins
                .requestMatchers("/api/playlists/**").authenticated()
                // changing the catalog
                .requestMatchers(CATALOG).hasRole("ADMIN")
                .anyRequest().authenticated());

        return http.build();
    }
}
