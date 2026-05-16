package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when the search query is blank or shorter than the minimum
 * allowed length (2 characters).
 *
 * Thrown by: FoodSearchController, FoodEvaluationController
 * HTTP status: 400 Bad Request
 */
public class InvalidQueryException extends NutriPlanException {

    public InvalidQueryException(String query) {
        super(HttpStatus.BAD_REQUEST,
            "Search query is invalid: '%s'. Query must be at least 2 characters.".formatted(query));
    }
}
