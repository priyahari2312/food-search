package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when the USDA FoodData Central API is unreachable or returns
 * a 5xx server error — meaning the upstream service itself is failing.
 *
 * Thrown by: UsdaApiClient
 * HTTP status: 503 Service Unavailable
 *
 * <p>Includes a {@code retryable} flag so the circuit breaker (v2) and
 * the exception handler can decide whether to suggest a retry.
 */
public class UsdaServiceUnavailableException extends NutriPlanException {

    public UsdaServiceUnavailableException(String detail, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE,
            "USDA food data service is currently unavailable. Please try again later. Detail: " + detail,
            cause);
    }

    public UsdaServiceUnavailableException(String detail) {
        super(HttpStatus.SERVICE_UNAVAILABLE,
            "USDA food data service is currently unavailable. Please try again later. Detail: " + detail);
    }
}
