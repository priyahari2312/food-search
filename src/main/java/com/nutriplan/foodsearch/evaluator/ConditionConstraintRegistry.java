package com.nutriplan.foodsearch.evaluator;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Source-of-truth registry mapping condition IDs to their raw nutrient constraints.
 *
 * <p>This mirrors the conditions.json used in the React frontend. Keeping it in
 * Java avoids a round-trip to the frontend and lets the backend enforce constraints
 * independently.
 *
 * <p>Constraint values are per-serving (100g basis from USDA data).
 * For perKg constraints the caller supplies the patient weight and this class
 * returns the raw per-kg value — multiplication happens in ConstraintMerger.
 *
 * <p>To add a new condition: add an entry to CONDITIONS_MAP.
 * Field names in RawConstraint.nutrient must match Food field names exactly.
 */
@Component
public class ConditionConstraintRegistry {

    public record RawConstraint(
        String nutrient,
        Double max,           // upper limit, null = no limit
        Double min,           // lower limit, null = no limit
        boolean perKg,        // if true, max/min are per kg of body weight
        String conditionLabel // used in reason messages
    ) {}

    private static final Map<String, List<RawConstraint>> CONDITIONS_MAP = Map.of(

        "type_2_diabetes", List.of(
            // Carbs: ≤45g per meal (ADA general guidance)
            new RawConstraint("carbsG",      45.0,  null,  false, "diabetes carbs"),
            // Fiber: ≥25g/day; check per-serving as ≥3g minimum signal
            new RawConstraint("fiberG",      null,   3.0,  false, "diabetes fiber"),
            // Sodium: ≤2300mg/day, flag per-serving >575mg (25% of daily)
            new RawConstraint("sodiumMg",   575.0,  null,  false, "diabetes sodium")
        ),

        "ckd_stage_3", List.of(
            // Potassium: ≤2000mg/day; per-serving flag >500mg (25% of daily)
            new RawConstraint("potassiumMg", 500.0, null,  false, "CKD potassium"),
            // Phosphorus: ≤800mg/day; per-serving flag >200mg
            new RawConstraint("phosphorusMg",200.0, null,  false, "CKD phosphorus"),
            // Sodium: ≤1500mg/day (stricter than diabetes); per-serving >375mg
            new RawConstraint("sodiumMg",   375.0,  null,  false, "CKD sodium"),
            // Protein: 0.8g per kg/day; per-serving limit applied with patient weight
            new RawConstraint("proteinG",    0.8,   null,  true,  "CKD protein")
        )
    );

    /**
     * Returns the raw constraints for a condition, or an empty list if unknown.
     * Callers should log a warning for unknown condition IDs.
     */
    public List<RawConstraint> getConstraints(String conditionId) {
        return CONDITIONS_MAP.getOrDefault(conditionId, List.of());
    }

    /**
     * Returns all known condition IDs — useful for validation.
     */
    public java.util.Set<String> knownConditions() {
        return CONDITIONS_MAP.keySet();
    }
}
