package com.nutriplan.foodsearch.evaluator.constraint;

import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import com.nutriplan.foodsearch.evaluator.ConditionId;
import com.nutriplan.foodsearch.model.Food;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Type2DiabetesRule")
class Type2DiabetesRuleTest {

    private Type2DiabetesRule rule;
    private PatientContext ctx;

    @BeforeEach
    void setUp() {
        rule = new Type2DiabetesRule();
        ctx = new PatientContext();
        ctx.setConditions(List.of(ConditionId.TYPE_2_DIABETES));
        ctx.setWeightKg(70.0);
        ctx.setAllergies(List.of());
    }

    private Food food(double carbsG, double fiberG, double sodiumMg) {
        return Food.builder().id("1").name("test")
            .caloriesKcal(100).proteinG(5).fatG(2)
            .carbsG(carbsG).fiberG(fiberG).sodiumMg(sodiumMg)
            .potassiumMg(100).phosphorusMg(50).build();
    }

    @Test @DisplayName("conditionId = TYPE_2_DIABETES")
    void conditionId() {
        assertThat(rule.getConditionId()).isEqualTo(ConditionId.TYPE_2_DIABETES);
    }

    @Test @DisplayName("applicable when patient has TYPE_2_DIABETES")
    void applicable() {
        assertThat(rule.isApplicable(ctx)).isTrue();
    }

    @Test @DisplayName("not applicable for CKD-only patient")
    void notApplicable() {
        ctx.setConditions(List.of(ConditionId.CKD_STAGE_3));
        assertThat(rule.isApplicable(ctx)).isFalse();
    }

    @Test @DisplayName("all within limits → SAFE, empty reasons")
    void allSafe() {
        var result = rule.evaluate(food(30.0, 5.0, 200.0), ctx);
        assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
        assertThat(result.getReasons()).isEmpty();
    }

    @Test @DisplayName("carbs = 46g → VIOLATION")
    void carbsViolation() {
        var result = rule.evaluate(food(46.0, 5.0, 200.0), ctx);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        assertThat(result.getReasons()).anyMatch(r -> r.contains("carbsG"));
    }

    @Test @DisplayName("fiber = 2g → VIOLATION")
    void fiberViolation() {
        assertThat(rule.evaluate(food(30.0, 2.0, 200.0), ctx).getVerdict())
            .isEqualTo(Verdict.VIOLATION);
    }

    @Test @DisplayName("sodium = 530mg → WARNING (within 10% of 575mg)")
    void sodiumWarning() {
        assertThat(rule.evaluate(food(30.0, 5.0, 530.0), ctx).getVerdict())
            .isEqualTo(Verdict.WARNING);
    }

    @Test @DisplayName("sodium = 576mg → VIOLATION")
    void sodiumViolation() {
        assertThat(rule.evaluate(food(30.0, 5.0, 576.0), ctx).getVerdict())
            .isEqualTo(Verdict.VIOLATION);
    }
}
