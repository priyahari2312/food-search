package com.nutriplan.foodsearch.evaluator.constraint;

import com.nutriplan.foodsearch.evaluator.ConditionId;
import com.nutriplan.foodsearch.evaluator.NutrientConstraint;
import com.nutriplan.foodsearch.dto.PatientContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Clinical rule for Type 2 Diabetes.
 * Uses {@link ConditionId#TYPE_2_DIABETES} — no string literals.
 */
@Component
public class Type2DiabetesRule extends AbstractNutrientRule {

    public Type2DiabetesRule() {
        super(ConditionId.TYPE_2_DIABETES);
    }

    @Override
    protected List<NutrientConstraint> constraints(PatientContext context) {
        return List.of(
            NutrientConstraint.builder()
                .nutrient("carbsG").max(45.0)
                .label(ConditionId.TYPE_2_DIABETES.getDisplayName() + " carbs")
                .build(),
            NutrientConstraint.builder()
                .nutrient("fiberG").min(3.0)
                .label(ConditionId.TYPE_2_DIABETES.getDisplayName() + " fiber")
                .build(),
            NutrientConstraint.builder()
                .nutrient("sodiumMg").max(575.0)
                .label(ConditionId.TYPE_2_DIABETES.getDisplayName() + " sodium")
                .build()
        );
    }
}
