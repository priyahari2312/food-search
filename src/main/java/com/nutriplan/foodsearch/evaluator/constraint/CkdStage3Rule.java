package com.nutriplan.foodsearch.evaluator.constraint;

import com.nutriplan.foodsearch.evaluator.ConditionId;
import com.nutriplan.foodsearch.evaluator.NutrientConstraint;
import com.nutriplan.foodsearch.dto.PatientContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Clinical rule for Chronic Kidney Disease Stage 3.
 * Uses {@link ConditionId#CKD_STAGE_3} — no string literals.
 */
@Component
public class CkdStage3Rule extends AbstractNutrientRule {

    private static final double PROTEIN_G_PER_KG = 0.8;

    public CkdStage3Rule() {
        super(ConditionId.CKD_STAGE_3);
    }

    @Override
    protected List<NutrientConstraint> constraints(PatientContext context) {
        double proteinMaxG = PROTEIN_G_PER_KG * context.getWeightKg();
        String label = ConditionId.CKD_STAGE_3.getDisplayName();

        return List.of(
            NutrientConstraint.builder()
                .nutrient("potassiumMg").max(500.0)
                .label(label + " potassium").build(),
            NutrientConstraint.builder()
                .nutrient("phosphorusMg").max(200.0)
                .label(label + " phosphorus").build(),
            NutrientConstraint.builder()
                .nutrient("sodiumMg").max(375.0)
                .label(label + " sodium").build(),
            NutrientConstraint.builder()
                .nutrient("proteinG").max(proteinMaxG)
                .label(label + " protein").build()
        );
    }
}
