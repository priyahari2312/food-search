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

@DisplayName("CkdStage3Rule")
class CkdStage3RuleTest {

    private CkdStage3Rule rule;
    private PatientContext ctx70kg;

    @BeforeEach
    void setUp() {
        rule = new CkdStage3Rule();
        ctx70kg = patient(70.0);
    }

    private PatientContext patient(double weightKg) {
        PatientContext p = new PatientContext();
        p.setConditions(List.of(ConditionId.CKD_STAGE_3));
        p.setWeightKg(weightKg);
        p.setAllergies(List.of());
        return p;
    }

    private Food food(double sodiumMg, double potassiumMg,
                      double phosphorusMg, double proteinG) {
        return Food.builder().id("1").name("test")
            .caloriesKcal(100).fatG(2).carbsG(10).fiberG(2)
            .sodiumMg(sodiumMg).potassiumMg(potassiumMg)
            .phosphorusMg(phosphorusMg).proteinG(proteinG).build();
    }

    @Test @DisplayName("conditionId = CKD_STAGE_3")
    void conditionId() {
        assertThat(rule.getConditionId()).isEqualTo(ConditionId.CKD_STAGE_3);
    }

    @Test @DisplayName("all within limits → SAFE")
    void allSafe() {
        var result = rule.evaluate(food(200.0, 300.0, 100.0, 20.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
    }

    @Test @DisplayName("sodium > 375mg → VIOLATION")
    void sodiumViolation() {
        var result = rule.evaluate(food(400.0, 300.0, 100.0, 20.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        assertThat(result.getReasons()).anyMatch(r -> r.contains("sodiumMg"));
    }

    @Test @DisplayName("potassium > 500mg → VIOLATION")
    void potassiumViolation() {
        var result = rule.evaluate(food(200.0, 600.0, 100.0, 20.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        assertThat(result.getReasons()).anyMatch(r -> r.contains("potassiumMg"));
    }

    @Test @DisplayName("phosphorus > 200mg → VIOLATION")
    void phosphorusViolation() {
        var result = rule.evaluate(food(200.0, 300.0, 250.0, 20.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
    }

    @Test @DisplayName("protein limit = 0.8g × 70kg = 56g — 65g protein → VIOLATION")
    void proteinPerKg70kg() {
        var result = rule.evaluate(food(200.0, 300.0, 100.0, 65.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        assertThat(result.getReasons()).anyMatch(r -> r.contains("proteinG"));
    }

    @Test @DisplayName("protein limit scales with weight — 0.8g × 100kg = 80g")
    void proteinPerKg100kg() {
        // 75g protein, 100kg patient → limit 80g → SAFE
        var result = rule.evaluate(food(200.0, 300.0, 100.0, 75.0), patient(100.0));
        assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
    }

    @Test @DisplayName("multiple violations → all reasons present")
    void multipleViolations() {
        var result = rule.evaluate(food(400.0, 600.0, 100.0, 20.0), ctx70kg);
        assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        assertThat(result.getReasons()).hasSizeGreaterThanOrEqualTo(2);
    }
}
