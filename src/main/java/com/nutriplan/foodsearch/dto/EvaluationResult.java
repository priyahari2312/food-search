package com.nutriplan.foodsearch.dto;

import com.nutriplan.foodsearch.evaluator.ClinicalRule;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Result produced by a single {@link ClinicalRule} evaluating one food.
 *
 * <p>The rule engine collects one {@code EvaluationResult} per applicable rule,
 * then reduces them to a single {@link EvaluatedFood}
 * by taking the worst verdict and merging all reasons.
 *
 * Example:
 * <pre>
 * EvaluationResult.of(Verdict.VIOLATION,
 *     "sodiumMg 480mg exceeds CKD limit of 375mg",
 *     "potassiumMg 520mg exceeds CKD limit of 500mg")
 * </pre>
 */
@Data
@Builder
public class EvaluationResult {

    /** Worst verdict produced by this rule for this food. */
    private Verdict verdict;

    /**
     * Human-readable reasons for WARNING or VIOLATION verdicts.
     * Empty for SAFE results.
     */
    private List<String> reasons;

    /** Name of the rule that produced this result — used for debugging. */
    private String ruleName;

    // ── factory methods ────────────────────────────────────────────────────

    public static EvaluationResult safe(String ruleName) {
        return EvaluationResult.builder()
            .verdict(Verdict.SAFE)
            .reasons(List.of())
            .ruleName(ruleName)
            .build();
    }

    public static EvaluationResult of(String ruleName, Verdict verdict, List<String> reasons) {
        return EvaluationResult.builder()
            .verdict(verdict)
            .reasons(List.copyOf(reasons))
            .ruleName(ruleName)
            .build();
    }

    public boolean isSafe() {
        return verdict == Verdict.SAFE;
    }
}
