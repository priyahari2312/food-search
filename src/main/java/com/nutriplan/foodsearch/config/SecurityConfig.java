package com.nutriplan.foodsearch.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security configuration for stateless API-key authentication.
 *
 * <h3>Security model</h3>
 * <ul>
 *   <li>Stateless — no HTTP session, no cookies.</li>
 *   <li>All {@code /api/**} endpoints require a valid {@code X-API-Key} header.</li>
 *   <li>Swagger UI, OpenAPI JSON, and the health endpoint are public
 *       so the interactive docs and container probes work without a key.</li>
 *   <li>CSRF disabled — irrelevant for a stateless API (no browser session).</li>
 * </ul>
 *
 * <h3>Public endpoints</h3>
 * <pre>
 *   /swagger-ui/**      — Swagger UI browser interface
 *   /swagger-ui.html    — redirect to /swagger-ui/index.html
 *   /v3/api-docs/**     — raw OpenAPI JSON (Postman, CI tools)
 *   /api/foods/health   — Docker / Kubernetes liveness probe
 * </pre>
 *
 * <h3>Protected endpoints</h3>
 * <pre>
 *   /api/foods/search   — requires X-API-Key
 *   /api/foods/evaluate — requires X-API-Key
 * </pre>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * The valid API key loaded from the environment.
     * Set {@code NUTRIPLAN_API_KEY} in your environment or {@code .env} file.
     */
    @Value("${nutriplan.api.key}")
    private String apiKey;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ── disable CSRF — stateless API, no browser session ──────────
                .csrf(AbstractHttpConfigurer::disable)

                // ── stateless — never create or use an HTTP session ───────────
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // ── route authorisation ───────────────────────────────────────
                .authorizeHttpRequests(auth -> auth
                        // public: Swagger UI + OpenAPI docs + health probe
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/api/foods/health",
                                "/webjars/**"
                        ).permitAll()
                        // everything else requires authentication
                        .anyRequest().authenticated()
                )

                // ── register API key filter before Spring's default auth filter
                .addFilterBefore(
                        new ApiKeyAuthFilter(apiKey),
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
