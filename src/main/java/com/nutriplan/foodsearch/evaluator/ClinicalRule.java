package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.dto.EvaluationResult;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.dto.PatientContext;

/**
 * Strategy interface for a single clinical dietary rule.
 *
 * <p>{@link #getConditionId()} now returns {@link ConditionId} — a compile-time
 * checked enum constant — instead of a plain {@code String}. This means:
 * <ul>
 *   <li>Typos in condition IDs are caught at compile time, not runtime.</li>
 *   <li>The IDE can find all usages of a condition across the codebase.</li>
 *   <li>Adding a condition to the enum without adding a rule triggers
 *       a compiler warning in exhaustive switch expressions.</li>
 * </ul>
 */
public interface ClinicalRule {

    /**
     * Returns the enum constant identifying the condition this rule handles.
     * The enum's {@code id} field carries the wire-format string
     * (e.g. {@code "type_2_diabetes"}).
     */
    ConditionId getConditionId();

    /**
     * Returns true if this rule applies to the given patient.
     * Default: checks whether the patient's condition list contains this
     * rule's {@link ConditionId}.
     */
    default boolean isApplicable(PatientContext context) {
        return context.getConditions() != null
                && context.getConditions().contains(getConditionId());
    }

    /**
     * Evaluates the food against this rule's clinical constraints.
     * Must never throw — return SAFE and log a warning on unexpected input.
     */
    EvaluationResult evaluate(Food food, PatientContext context);
}
