package com.nutriplan.foodsearch.evaluator;

import lombok.Builder;
import lombok.Data;

/**
 * A resolved, per-nutrient constraint after all per-kg calculations have been applied.
 * This is the canonical form used by ConstraintMerger and FoodEvaluator —
 * it never leaves the service layer.
 */
@Data
@Builder
public class NutrientConstraint {

    /**
     * Nutrient field name on Food — must match exactly.
     * E.g. "sodiumMg", "carbsG", "proteinG", "potassiumMg", "phosphorusMg".
     */
    private String nutrient;

    /**
     * Upper limit in the nutrient's natural unit (g or mg).
     * Null means no upper limit from this constraint.
     */
    private Double max;

    /**
     * Lower limit in the nutrient's natural unit.
     * Null means no lower limit from this constraint.
     */
    private Double min;

    /**
     * Display label used in reason messages — e.g. "CKD sodium", "diabetes carbs".
     * Set to the most restrictive condition's name after merging.
     */
    private String label;
}
