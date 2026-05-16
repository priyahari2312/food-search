package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all NutriPlan application exceptions.
 *
 * Every subclass must declare:
 * <ul>
 *   <li>An {@link HttpStatus} — the HTTP status code to return</li>
 *   <li>A user-safe message — never include internal details here</li>
 * </ul>
 *
 * The cause (if any) is passed to the superclass for logging
 * but is never serialised into the API response.
 */
public abstract class NutriPlanException extends RuntimeException {

    private final HttpStatus status;

    protected NutriPlanException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    protected NutriPlanException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
