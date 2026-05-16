package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when the USDA API returns 429 Too Many Requests.
 *
 * Thrown by: UsdaApiClient
 * HTTP status: 429 Too Many Requests
 *
 * <p>The {@code retryAfterSeconds} value is parsed from the USDA
 * {@code Retry-After} response header when present, defaulting to 60s.
 * GlobalExceptionHandler adds this value as both a response header
 * and a field in {@link ApiErrorResponse}.
 */
public class RateLimitException extends NutriPlanException {

    private static final int DEFAULT_RETRY_AFTER_SECONDS = 60;

    private final int retryAfterSeconds;

    public RateLimitException() {
        this(DEFAULT_RETRY_AFTER_SECONDS);
    }

    public RateLimitException(int retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS,
            "USDA API rate limit exceeded. Please retry after %d seconds."
                .formatted(retryAfterSeconds));
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
