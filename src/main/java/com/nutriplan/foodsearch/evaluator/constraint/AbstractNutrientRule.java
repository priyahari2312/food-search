package com.nutriplan.foodsearch.evaluator.constraint;

import com.nutriplan.foodsearch.evaluator.ClinicalRule;
import com.nutriplan.foodsearch.evaluator.ConditionId;
import com.nutriplan.foodsearch.dto.EvaluationResult;
import com.nutriplan.foodsearch.evaluator.NutrientConstraint;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for nutrient-threshold-based clinical rules.
 *
 * <p>Subclasses pass a {@link ConditionId} enum constant to the constructor —
 * no string literals anywhere in the rule hierarchy.
 */
@Slf4j
public abstract class AbstractNutrientRule implements ClinicalRule {

    private static final double WARNING_THRESHOLD = 0.10;

    private final ConditionId conditionId;

    protected AbstractNutrientRule(ConditionId conditionId) {
        this.conditionId = conditionId;
    }

    @Override
    public final ConditionId getConditionId() {
        return conditionId;
    }

    protected abstract List<NutrientConstraint> constraints(PatientContext context);

    @Override
    public EvaluationResult evaluate(Food food, PatientContext context) {
        Verdict worst = Verdict.SAFE;
        List<String> reasons = new ArrayList<>();

        for (NutrientConstraint constraint : constraints(context)) {
            double value = readNutrient(food, constraint.getNutrient());
            String unit  = unitFor(constraint.getNutrient());

            if (constraint.getMax() != null) {
                double max = constraint.getMax();
                if (value > max) {
                    worst = worst.worst(Verdict.VIOLATION);
                    reasons.add("%s %.1f%s exceeds %s limit of %.0f%s"
                        .formatted(constraint.getNutrient(), value, unit,
                            constraint.getLabel(), max, unit));
                } else if (value > max * (1 - WARNING_THRESHOLD)) {
                    worst = worst.worst(Verdict.WARNING);
                    reasons.add("%s %.1f%s is approaching %s limit of %.0f%s"
                        .formatted(constraint.getNutrient(), value, unit,
                            constraint.getLabel(), max, unit));
                }
            }

            if (constraint.getMin() != null) {
                double min = constraint.getMin();
                if (value < min) {
                    worst = worst.worst(Verdict.VIOLATION);
                    reasons.add("%s %.1f%s is below %s minimum of %.1f%s"
                        .formatted(constraint.getNutrient(), value, unit,
                            constraint.getLabel(), min, unit));
                }
            }
        }

        // Use enum's getId() for the reason label — still human-readable
        return EvaluationResult.of(conditionId.getId(), worst, reasons);
    }

    private double readNutrient(Food food, String fieldName) {
        try {
            Field field = Food.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object val = field.get(food);
            return val instanceof Number n ? n.doubleValue() : 0.0;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.warn("Rule '{}': field '{}' not found on Food",
                conditionId.getId(), fieldName);
            return 0.0;
        }
    }

    private String unitFor(String nutrient) {
        if (nutrient.endsWith("Mg"))   return "mg";
        if (nutrient.endsWith("G"))    return "g";
        if (nutrient.endsWith("Kcal")) return "kcal";
        return "";
    }
}
