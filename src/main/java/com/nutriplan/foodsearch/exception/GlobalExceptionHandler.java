package com.nutriplan.foodsearch.exception;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HexFormat;
import java.util.List;
import java.util.Random;

/**
 * Centralised exception handler — catches every exception thrown from any
 * controller and maps it to a consistent {@link ApiErrorResponse}.
 *
 * <h3>Handler priority</h3>
 * Spring picks the most specific handler first. Order here:
 * <ol>
 *   <li>Specific NutriPlan exceptions (best messages)</li>
 *   <li>Spring MVC exceptions (validation, missing params)</li>
 *   <li>Generic {@code Exception} fallback (safety net)</li>
 * </ol>
 *
 * <h3>What never leaks</h3>
 * <ul>
 *   <li>Stack traces</li>
 *   <li>Internal class names or package paths</li>
 *   <li>Database or Redis connection strings</li>
 *   <li>USDA API key</li>
 * </ul>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ── Client errors (400 / 422) ──────────────────────────────────────────

    /**
     * Handles @Valid failures on @RequestBody.
     * Returns 422 with a per-field breakdown.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex) {

        List<ApiErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(fe -> ApiErrorResponse.FieldError.builder()
                .field(fe.getField())
                .message(fe.getDefaultMessage())
                .build())
            .toList();

        log.debug("Validation failed: {}", fieldErrors);

        return ResponseEntity
            .status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                .error("Validation failed")
                .message("Request body contains invalid fields")
                .traceId(traceId())
                .fieldErrors(fieldErrors)
                .build());
    }

    /**
     * Handles missing required query parameters (e.g. ?query= omitted).
     * Returns 400.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(
            MissingServletRequestParameterException ex) {

        log.debug("Missing request parameter: {}", ex.getParameterName());

        return ResponseEntity
            .badRequest()
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad request")
                .message("Required parameter '%s' is missing".formatted(ex.getParameterName()))
                .traceId(traceId())
                .build());
    }

    /**
     * Handles invalid search query (blank, too short).
     * Returns 400.
     */
    @ExceptionHandler(InvalidQueryException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidQuery(InvalidQueryException ex) {
        log.debug("Invalid query: {}", ex.getMessage());

        return ResponseEntity
            .badRequest()
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad request")
                .message(ex.getMessage())
                .traceId(traceId())
                .build());
    }

    /**
     * Handles unknown condition ID in patient context.
     * Returns 422.
     */
    @ExceptionHandler(UnknownConditionException.class)
    public ResponseEntity<ApiErrorResponse> handleUnknownCondition(
            UnknownConditionException ex) {

        log.debug("Unknown condition id: {}", ex.getConditionId());

        return ResponseEntity
            .status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                .error("Unknown condition")
                .message(ex.getMessage())
                .traceId(traceId())
                .build());
    }

    // ── Upstream errors (429 / 502 / 503) ─────────────────────────────────

    /**
     * Handles USDA API rate limiting (429).
     * Adds Retry-After header and includes retryAfterSeconds in body.
     */
    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<ApiErrorResponse> handleRateLimit(RateLimitException ex) {
        log.warn("USDA rate limit hit — retry after {}s", ex.getRetryAfterSeconds());

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()));

        return ResponseEntity
            .status(HttpStatus.TOO_MANY_REQUESTS)
            .headers(headers)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error("Rate limit exceeded")
                .message(ex.getMessage())
                .traceId(traceId())
                .retryAfterSeconds(ex.getRetryAfterSeconds())
                .build());
    }

    /**
     * Handles USDA 4xx errors (bad API key, malformed request etc).
     * Returns 502 — this is our configuration problem, not the client's.
     */
    @ExceptionHandler(UsdaApiException.class)
    public ResponseEntity<ApiErrorResponse> handleUsdaApiError(UsdaApiException ex) {
        log.error("USDA API client error (upstream status {}): {}",
            ex.getUpstreamStatus(), ex.getMessage(), ex.getCause());

        return ResponseEntity
            .status(HttpStatus.BAD_GATEWAY)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.BAD_GATEWAY.value())
                .error("Upstream API error")
                .message("Unable to retrieve food data. Our team has been notified.")
                .traceId(traceId())
                .build());
    }

    /**
     * Handles USDA 5xx / connection failures.
     * Returns 503.
     */
    @ExceptionHandler(UsdaServiceUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleUsdaUnavailable(
            UsdaServiceUnavailableException ex) {

        log.error("USDA service unavailable: {}", ex.getMessage(), ex.getCause());

        return ResponseEntity
            .status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .error("Service unavailable")
                .message("Food data service is temporarily unavailable. Please try again shortly.")
                .traceId(traceId())
                .build());
    }

    // ── Server errors (500) ────────────────────────────────────────────────

    /**
     * Handles Redis cache failures.
     * Returns 500.
     */
    @ExceptionHandler(CacheException.class)
    public ResponseEntity<ApiErrorResponse> handleCacheError(CacheException ex) {
        log.error("Cache operation failed: {}", ex.getMessage(), ex.getCause());

        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal server error")
                .message("An internal error occurred. Please try again.")
                .traceId(traceId())
                .build());
    }

    /**
     * Handles ConditionConstraintRegistry / Food field name mismatch.
     * Returns 500. This is a programming error — log at ERROR level.
     */
    @ExceptionHandler(NutrientMappingException.class)
    public ResponseEntity<ApiErrorResponse> handleNutrientMapping(
            NutrientMappingException ex) {

        log.error("Nutrient mapping error — registry out of sync with Food model: {}",
            ex.getMessage());

        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal server error")
                .message("An internal configuration error occurred. Please contact support.")
                .traceId(traceId())
                .build());
    }

    /**
     * Catch-all safety net — handles any unexpected exception.
     * Logs at ERROR with full stack trace, but returns a generic 500
     * with NO internal details in the response body.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(Exception ex) {
        String trace = traceId();
        log.error("Unhandled exception [traceId={}]: {}", trace, ex.getMessage(), ex);

        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiErrorResponse.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal server error")
                .message("An unexpected error occurred. Reference: " + trace)
                .traceId(trace)
                .build());
    }

    // ── helpers ────────────────────────────────────────────────────────────

    /**
     * Returns the MDC traceId if set (by a request filter), or generates
     * a short random hex string so every error has a correlation handle.
     */
    private String traceId() {
        String mdc = MDC.get("traceId");
        if (mdc != null && !mdc.isBlank()) return mdc;
        byte[] bytes = new byte[4];
        new Random().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
