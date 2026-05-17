package com.nutriplan.foodsearch.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Servlet filter that validates the {@code X-API-Key} request header.
 *
 * <h3>Flow</h3>
 * <pre>
 *   Request arrives
 *     ├─ header missing or blank  → 401 Unauthorized (JSON)
 *     ├─ header value wrong       → 403 Forbidden (JSON)
 *     └─ header value correct     → sets SecurityContext → chain continues
 * </pre>
 *
 * <h3>Why OncePerRequestFilter?</h3>
 * Guarantees exactly one execution per request — safe for async dispatch
 * and forward dispatch chains in Spring MVC.
 *
 * <h3>What is NOT done here</h3>
 * <ul>
 *   <li>No database lookup — the key is compared directly to the configured
 *       value. For multi-tenant keys, replace with a key store lookup.</li>
 *   <li>No timing-safe comparison — {@link String#equals} is used here
 *       for clarity. For production hardening replace with
 *       {@code MessageDigest.isEqual()} to prevent timing attacks.</li>
 * </ul>
 */
@Slf4j
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    static final String API_KEY_HEADER = "X-API-Key";
    private static final String ROLE_API_CLIENT = "API_CLIENT";

    private final String validApiKey;

    public ApiKeyAuthFilter(String validApiKey) {
        this.validApiKey = validApiKey;
    }

    @Override
    public void doFilterInternal(HttpServletRequest request,
                                 HttpServletResponse response,
                                 FilterChain filterChain)
            throws ServletException, IOException {

        String requestedKey = request.getHeader(API_KEY_HEADER);

        // ── missing header ─────────────────────────────────────────────────
        if (requestedKey == null || requestedKey.isBlank()) {
            log.debug("Request rejected — {} header missing [uri={}]",
                API_KEY_HEADER, request.getRequestURI());
            writeError(response, HttpStatus.UNAUTHORIZED,
                "Missing API key. Include a valid X-API-Key header.");
            return;
        }

        // ── invalid key ────────────────────────────────────────────────────
        if (!validApiKey.equals(requestedKey)) {
            log.warn("Request rejected — invalid API key [uri={}]",
                request.getRequestURI());
            writeError(response, HttpStatus.FORBIDDEN,
                "Invalid API key.");
            return;
        }

        // ── valid key — set authentication in SecurityContext ──────────────
        var auth = new UsernamePasswordAuthenticationToken(
            "api-client", null,
            List.of(new SimpleGrantedAuthority("ROLE_" + ROLE_API_CLIENT))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        log.debug("API key validated [uri={}]", request.getRequestURI());
        filterChain.doFilter(request, response);
    }

    /**
     * Writes a minimal JSON error body directly to the response.
     * Bypasses GlobalExceptionHandler intentionally — the filter runs
     * before the dispatcher servlet so Spring MVC exception handling
     * is not available here.
     */
    private void writeError(HttpServletResponse response,
                            HttpStatus status,
                            String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
            {
              "status": %d,
              "error": "%s",
              "message": "%s"
            }
            """.formatted(status.value(), status.getReasonPhrase(), message));
    }

    @Override
    public boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/webjars")
                || path.equals("/api/foods/health");
    }
}
