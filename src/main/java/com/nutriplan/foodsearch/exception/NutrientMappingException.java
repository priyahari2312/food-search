package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when {@code FoodEvaluator} cannot find a field named in
 * {@code ConditionConstraintRegistry} on the {@code Food} model.
 *
 * Thrown by: FoodEvaluator.getNutrientValue()
 * HTTP status: 500 Internal Server Error
 *
 * <p>This is a <strong>programming error</strong> — it means a nutrient
 * field name in the registry does not match any field on {@code Food}.
 * It should never occur in production; it surfaces immediately in dev
 * and CI when a field is renamed or removed.
 *
 * <p>Replaces the previous silent {@code log.warn + return 0.0} which
 * would have produced silently wrong evaluation results.
 */
public class NutrientMappingException extends NutriPlanException {

    public NutrientMappingException(String fieldName) {
        super(HttpStatus.INTERNAL_SERVER_ERROR,
            "Nutrient field '%s' does not exist on Food. Check ConditionConstraintRegistry."
                .formatted(fieldName));
    }
}
