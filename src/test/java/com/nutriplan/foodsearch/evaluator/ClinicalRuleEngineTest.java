package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import com.nutriplan.foodsearch.evaluator.constraint.CkdStage3Rule;
import com.nutriplan.foodsearch.evaluator.constraint.Type2DiabetesRule;
import com.nutriplan.foodsearch.model.Food;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static com.nutriplan.foodsearch.evaluator.ConditionId.CKD_STAGE_3;
import static com.nutriplan.foodsearch.evaluator.ConditionId.TYPE_2_DIABETES;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ClinicalRuleEngine")
class ClinicalRuleEngineTest {

    private ClinicalRuleEngine engine;

    @BeforeEach
    void setUp() {
        engine = new ClinicalRuleEngine(List.of(
            new Type2DiabetesRule(),
            new CkdStage3Rule()
        ));
    }

    // ── fixtures ───────────────────────────────────────────────────────────

    private Food food(String name, double carbsG, double sodiumMg,
                      double potassiumMg, double proteinG,
                      double fiberG, double phosphorusMg) {
        return Food.builder()
            .id("1").name(name).caloriesKcal(200).fatG(5)
            .carbsG(carbsG).proteinG(proteinG).fiberG(fiberG)
            .sodiumMg(sodiumMg).potassiumMg(potassiumMg)
            .phosphorusMg(phosphorusMg).build();
    }

    private PatientContext patient(double weightKg, ConditionId... conditions) {
        PatientContext p = new PatientContext();
        p.setConditions(List.of(conditions));
        p.setWeightKg(weightKg);
        p.setAllergies(List.of());
        return p;
    }

    private PatientContext patientWithAllergies(double weightKg,
            List<ConditionId> conditions, List<String> allergies) {
        PatientContext p = new PatientContext();
        p.setConditions(conditions);
        p.setWeightKg(weightKg);
        p.setAllergies(allergies);
        return p;
    }

    private EvaluatedFood first(Optional<List<Food>> foods, PatientContext patient) {
        return engine.evaluate(foods, patient).get(0);
    }

    // ── Optional food list handling ────────────────────────────────────────

    @Nested
    @DisplayName("Optional<List<Food>> handling")
    class OptionalHandling {

        @Test
        @DisplayName("empty Optional returns empty list")
        void emptyOptional() {
            var result = engine.evaluate(Optional.empty(), patient(70.0, TYPE_2_DIABETES));
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Optional with empty list returns empty result list")
        void optionalWithEmptyList() {
            var result = engine.evaluate(Optional.of(List.of()), patient(70.0, TYPE_2_DIABETES));
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Optional with foods evaluates each food")
        void optionalWithFoods() {
            var foods = Optional.of(List.of(
                food("Chicken", 0.0, 74.0, 220.0, 22.0, 0.0, 150.0),
                food("Banana",  20.0, 100.0, 600.0, 3.0, 2.0, 80.0)
            ));
            var result = engine.evaluate(foods, patient(70.0, CKD_STAGE_3));
            assertThat(result).hasSize(2);
        }
    }

    // ── Type 2 Diabetes rule ───────────────────────────────────────────────

    @Nested
    @DisplayName("Type2DiabetesRule")
    class DiabetesOnly {

        @Test
        @DisplayName("food within all limits → SAFE")
        void safe() {
            var result = first(
                Optional.of(List.of(food("Brown rice", 30.0, 200.0, 100.0, 3.0, 4.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
            assertThat(result.getReasons()).isEmpty();
        }

        @Test
        @DisplayName("carbs > 45g → VIOLATION")
        void carbsViolation() {
            var result = first(
                Optional.of(List.of(food("White pasta", 60.0, 200.0, 100.0, 5.0, 1.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
            assertThat(result.getReasons()).anyMatch(r -> r.contains("carbsG"));
        }

        @Test
        @DisplayName("fiber < 3g minimum → VIOLATION")
        void fiberViolation() {
            var result = first(
                Optional.of(List.of(food("White bread", 30.0, 200.0, 100.0, 3.0, 0.5, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        }

        @Test
        @DisplayName("sodium within 10% of 575mg → WARNING")
        void sodiumWarning() {
            var result = first(
                Optional.of(List.of(food("Salted snack", 20.0, 520.0, 100.0, 3.0, 4.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.getVerdict()).isEqualTo(Verdict.WARNING);
            assertThat(result.getReasons()).anyMatch(r -> r.contains("approaching"));
        }
    }

    // ── CKD rule ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("CkdStage3Rule")
    class CkdOnly {

        @Test
        @DisplayName("sodium > 375mg → VIOLATION")
        void sodiumViolation() {
            var result = first(
                Optional.of(List.of(food("Salty fish", 0.0, 450.0, 100.0, 5.0, 0.0, 80.0))),
                patient(70.0, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
            assertThat(result.getReasons()).anyMatch(r -> r.contains("sodiumMg"));
        }

        @Test
        @DisplayName("protein limit = 0.8g × weightKg — 70kg → 56g")
        void proteinPerKg() {
            var result = first(
                Optional.of(List.of(food("Protein bar", 10.0, 100.0, 100.0, 65.0, 2.0, 80.0))),
                patient(70.0, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
            assertThat(result.getReasons()).anyMatch(r -> r.contains("proteinG"));
        }

        @Test
        @DisplayName("potassium > 500mg → VIOLATION")
        void potassiumViolation() {
            var result = first(
                Optional.of(List.of(food("Banana", 20.0, 100.0, 600.0, 3.0, 2.0, 80.0))),
                patient(70.0, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        }
    }

    // ── multi-condition ────────────────────────────────────────────────────

    @Nested
    @DisplayName("multi-condition: TYPE_2_DIABETES + CKD_STAGE_3")
    class MultiCondition {

        @Test
        @DisplayName("safe for both → SAFE")
        void safeForBoth() {
            var result = first(
                Optional.of(List.of(food("Chicken breast", 0.0, 74.0, 220.0, 22.0, 0.0, 150.0))),
                patient(70.0, TYPE_2_DIABETES, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
        }

        @Test
        @DisplayName("sodium 400mg: SAFE for diabetes (≤575) but VIOLATION for CKD (≤375)")
        void ckdSodiumStricter() {
            var result = first(
                Optional.of(List.of(food("Processed food", 20.0, 400.0, 100.0, 5.0, 4.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        }

        @Test
        @DisplayName("VIOLATION beats WARNING — worst verdict wins overall")
        void violationBeatsWarning() {
            // sodium 520mg: WARNING for diabetes, VIOLATION for CKD
            var result = first(
                Optional.of(List.of(food("Salty snack", 20.0, 520.0, 100.0, 5.0, 4.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES, CKD_STAGE_3));
            assertThat(result.getVerdict()).isEqualTo(Verdict.VIOLATION);
        }

        @Test
        @DisplayName("reasons from all applicable rules are merged")
        void reasonsMerged() {
            var result = first(
                Optional.of(List.of(food("Problem food", 60.0, 400.0, 100.0, 5.0, 4.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES, CKD_STAGE_3));
            assertThat(result.getReasons()).hasSizeGreaterThanOrEqualTo(2);
        }
    }

    // ── applicability ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("applicability")
    class Applicability {

        @Test
        @DisplayName("CKD rule does not fire for TYPE_2_DIABETES-only patient")
        void ckdNotApplicable() {
            // potassium 600mg would VIOLATION under CKD — but CKD not in conditions
            var result = first(
                Optional.of(List.of(food("Banana", 20.0, 100.0, 600.0, 3.0, 3.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.getReasons()).noneMatch(r -> r.contains("potassiumMg"));
        }

        @Test
        @DisplayName("no conditions → SAFE regardless of nutrients")
        void noConditions() {
            PatientContext p = new PatientContext();
            p.setConditions(List.of());
            p.setWeightKg(70.0);
            p.setAllergies(List.of());
            var result = first(
                Optional.of(List.of(food("Anything", 90.0, 900.0, 900.0, 100.0, 0.0, 500.0))),
                p);
            assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
        }
    }

    // ── allergen detection ─────────────────────────────────────────────────

    @Nested
    @DisplayName("allergen detection")
    class AllergenDetection {

        @Test
        @DisplayName("peanut keyword in food name → allergenFlagged")
        void peanutFlagged() {
            var result = first(
                Optional.of(List.of(food("Peanut butter smooth", 10.0, 100.0, 200.0, 8.0, 2.0, 80.0))),
                patientWithAllergies(70.0, List.of(TYPE_2_DIABETES), List.of("peanut")));
            assertThat(result.isAllergenFlagged()).isTrue();
            assertThat(result.getFlaggedAllergens()).contains("peanut");
        }

        @Test
        @DisplayName("allergen flag independent of nutrient verdict")
        void allergenIndependentOfVerdict() {
            var result = first(
                Optional.of(List.of(food("Peanut oil", 0.0, 50.0, 50.0, 1.0, 4.0, 20.0))),
                patientWithAllergies(70.0, List.of(TYPE_2_DIABETES), List.of("peanut")));
            assertThat(result.getVerdict()).isEqualTo(Verdict.SAFE);
            assertThat(result.isAllergenFlagged()).isTrue();
        }

        @Test
        @DisplayName("no allergies in patient → nothing flagged")
        void noAllergiesNothingFlagged() {
            var result = first(
                Optional.of(List.of(food("Peanut butter", 10.0, 100.0, 200.0, 8.0, 2.0, 80.0))),
                patient(70.0, TYPE_2_DIABETES));
            assertThat(result.isAllergenFlagged()).isFalse();
        }
    }
}
