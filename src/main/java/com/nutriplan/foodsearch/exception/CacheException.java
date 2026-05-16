package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a Redis cache operation fails in a way that cannot be
 * recovered from (e.g. connection refused, serialisation error).
 *
 * Thrown by: FoodSearchService (via Spring Cache AOP)
 * HTTP status: 500 Internal Server Error
 *
 * <p>In v1, a cache failure is fatal for the request. In v2 this can
 * be demoted to a warning and the request can fall through to USDA
 * directly (cache-aside degradation pattern).
 */
public class CacheException extends NutriPlanException {

    public CacheException(String operation, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR,
            "Cache operation failed: " + operation,
            cause);
    }
}
