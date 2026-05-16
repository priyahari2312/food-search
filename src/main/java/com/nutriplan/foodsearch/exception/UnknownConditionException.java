package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

import java.util.Set;

/**
 * Thrown when a patient context contains a condition ID that is not
 * registered in {@code ConditionConstraintRegistry}.
 *
 * Thrown by: ConstraintMerger
 * HTTP status: 422 Unprocessable Entity
 *
 * <p>422 rather than 400 — the request is syntactically valid JSON
 * but semantically unprocessable because the condition is unknown.
 */
public class UnknownConditionException extends NutriPlanException {

    private final String conditionId;

    public UnknownConditionException(String conditionId, Set<String> knownConditions) {
        super(HttpStatus.UNPROCESSABLE_ENTITY,
            "Unknown condition id '%s'. Known conditions are: %s"
                .formatted(conditionId, knownConditions));
        this.conditionId = conditionId;
    }

    public String getConditionId() {
        return conditionId;
    }
}
