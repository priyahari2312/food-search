package com.nutriplan.foodsearch.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error response returned by GlobalExceptionHandler for every
 * non-2xx outcome. Never exposes stack traces or internal details.
 *
 * Example (validation failure):
 * <pre>
 * {
 *   "status":    422,
 *   "error":     "Validation failed",
 *   "message":   "Request body contains invalid fields",
 *   "traceId":   "a3f2b1c9",
 *   "timestamp": "2026-05-14T10:30:00Z",
 *   "fieldErrors": [
 *     { "field": "patient.weightKg", "message": "must be positive" }
 *   ]
 * }
 * </pre>
 *
 * {@code fieldErrors} is omitted when null (only present on 400/422).
 * {@code retryAfterSeconds} is omitted when null (only present on 429).
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiErrorResponse {

    /** HTTP status code (mirrored in the body for easy client parsing). */
    private int status;

    /** Short error category — e.g. "Bad request", "Service unavailable". */
    private String error;

    /** Human-readable description safe to show to end users. */
    private String message;

    /**
     * Correlation ID for log tracing. Populated from MDC "traceId" if
     * present, otherwise a short random hex string.
     */
    private String traceId;

    /** UTC timestamp of when the error occurred. */
    @Builder.Default
    private Instant timestamp = Instant.now();

    /**
     * Per-field validation errors. Only present on 400 / 422 responses
     * from {@code @Valid} failures. Null otherwise (omitted from JSON).
     */
    private List<FieldError> fieldErrors;

    /**
     * Seconds the client should wait before retrying. Only present on
     * 429 responses. Null otherwise (omitted from JSON).
     */
    private Integer retryAfterSeconds;

    /** A single field-level validation error. */
    @Data
    @Builder
    public static class FieldError {
        private String field;
        private String message;
    }
}
