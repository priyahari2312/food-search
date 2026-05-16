package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.model.PatientContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Merges constraints from all of a patient's conditions into one unified set.
 *
 * <h3>Merge strategy — strictest wins per nutrient</h3>
 * <ul>
 *   <li>For MAX constraints (upper limits): lowest max wins.
 *       A patient with both diabetes (sodium ≤575mg) and CKD (sodium ≤375mg)
 *       gets the CKD limit of 375mg.</li>
 *   <li>For MIN constraints (lower limits): highest min wins.
 *       A patient whose conditions require ≥3g fiber and ≥5g fiber
 *       gets the 5g requirement.</li>
 *   <li>perKg constraints are resolved to absolute values (×weightKg)
 *       before merging, so the comparison is always apples-to-apples.</li>
 *   <li>When two conditions both constrain the same nutrient, the label from
 *       the stricter condition is preserved for clear reason messages.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConstraintMerger {

    private final ConditionConstraintRegistry registry;

    /**
     * Resolves and merges all constraints for the given patient.
     *
     * @param patient Patient context from the request
     * @return One NutrientConstraint per nutrient, strictest limits applied
     */
    public List<NutrientConstraint> merge(PatientContext patient) {
        // nutrient name → working merged constraint
        Map<String, NutrientConstraint.NutrientConstraintBuilder> mergeMap = new HashMap<>();

        for (String conditionId : patient.getConditions()) {
            var rawConstraints = registry.getConstraints(conditionId);

            if (rawConstraints.isEmpty()) {
                log.warn("Unknown condition id '{}' — no constraints registered", conditionId);
                continue;
            }

            for (var raw : rawConstraints) {
                double resolvedMax = resolveMax(raw, patient.getWeightKg());
                double resolvedMin = resolveMin(raw, patient.getWeightKg());

                mergeMap.merge(
                    raw.nutrient(),
                    NutrientConstraint.builder()
                        .nutrient(raw.nutrient())
                        .max(raw.max() != null ? resolvedMax : null)
                        .min(raw.min() != null ? resolvedMin : null)
                        .label(raw.conditionLabel()),
                    (existing, incoming) -> mergeBuilders(existing, incoming, raw)
                );
            }
        }

        return mergeMap.values().stream()
            .map(NutrientConstraint.NutrientConstraintBuilder::build)
            .toList();
    }

    // ── private helpers ────────────────────────────────────────────────────

    private double resolveMax(ConditionConstraintRegistry.RawConstraint raw, double weightKg) {
        if (raw.max() == null) return Double.MAX_VALUE;
        return raw.perKg() ? raw.max() * weightKg : raw.max();
    }

    private double resolveMin(ConditionConstraintRegistry.RawConstraint raw, double weightKg) {
        if (raw.min() == null) return 0.0;
        return raw.perKg() ? raw.min() * weightKg : raw.min();
    }

    /**
     * Merges an incoming builder into an existing one.
     * For max: lowest value wins (strictest upper bound).
     * For min: highest value wins (strictest lower bound).
     * Label follows whichever side "won" (is more restrictive).
     */
    private NutrientConstraint.NutrientConstraintBuilder mergeBuilders(
        NutrientConstraint.NutrientConstraintBuilder existing,
        NutrientConstraint.NutrientConstraintBuilder incoming,
        ConditionConstraintRegistry.RawConstraint raw
    ) {
        NutrientConstraint e = existing.build();
        NutrientConstraint i = incoming.build();

        // Merge MAX — pick lowest (strictest upper limit)
        Double mergedMax = null;
        String maxLabel = e.getLabel();
        if (e.getMax() != null && i.getMax() != null) {
            if (i.getMax() < e.getMax()) {
                mergedMax = i.getMax();
                maxLabel = i.getLabel();
            } else {
                mergedMax = e.getMax();
            }
        } else if (e.getMax() != null) {
            mergedMax = e.getMax();
        } else if (i.getMax() != null) {
            mergedMax = i.getMax();
            maxLabel = i.getLabel();
        }

        // Merge MIN — pick highest (strictest lower limit)
        Double mergedMin = null;
        String minLabel = e.getLabel();
        if (e.getMin() != null && i.getMin() != null) {
            if (i.getMin() > e.getMin()) {
                mergedMin = i.getMin();
                minLabel = i.getLabel();
            } else {
                mergedMin = e.getMin();
            }
        } else if (e.getMin() != null) {
            mergedMin = e.getMin();
        } else if (i.getMin() != null) {
            mergedMin = i.getMin();
            minLabel = i.getLabel();
        }

        // Label: use whichever side was more restrictive (max takes precedence if both)
        String finalLabel = mergedMax != null ? maxLabel : minLabel;

        return NutrientConstraint.builder()
            .nutrient(e.getNutrient())
            .max(mergedMax)
            .min(mergedMin)
            .label(finalLabel);
    }
}
