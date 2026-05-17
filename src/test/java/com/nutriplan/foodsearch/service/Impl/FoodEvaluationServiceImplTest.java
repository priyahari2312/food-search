package com.nutriplan.foodsearch.service.Impl;

import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.EvaluationRequest;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import com.nutriplan.foodsearch.evaluator.ClinicalRuleEngine;
import com.nutriplan.foodsearch.evaluator.FoodEvaluator;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.service.FoodSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.nutriplan.foodsearch.evaluator.ConditionId.TYPE_2_DIABETES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FoodEvaluationServiceImpl")
class FoodEvaluationServiceImplTest {

    @Mock private FoodSearchService foodSearchService;
    @Mock private ClinicalRuleEngine ruleEngine;
    @Mock private FoodEvaluator foodEvaluator;

    @InjectMocks
    private FoodEvaluationServiceImpl service;

    // ── fixtures ───────────────────────────────────────────────────────────

    private EvaluationRequest request(String query) {
        PatientContext patient = new PatientContext();
        patient.setConditions(List.of(TYPE_2_DIABETES));
        patient.setWeightKg(70.0);
        patient.setAllergies(List.of());

        EvaluationRequest req = new EvaluationRequest();
        req.setQuery(query);
        req.setPatient(patient);
        return req;
    }

    private Food food(String name) {
        return Food.builder().id("1").name(name)
            .caloriesKcal(100).proteinG(5).fatG(2)
            .carbsG(10).fiberG(2).sodiumMg(100)
            .potassiumMg(100).phosphorusMg(50).build();
    }

    private EvaluatedFood evaluated(Food food) {
        return EvaluatedFood.builder()
            .food(food).verdict(Verdict.SAFE)
            .reasons(List.of()).allergenFlagged(false)
            .flaggedAllergens(List.of()).build();
    }

    // ── evaluate() ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("evaluate()")
    class Evaluate {

        @Test
        @DisplayName("delegates to ruleEngine when foods found")
        void delegatesToRuleEngine() {
            var req = request("chicken");
            var foods = List.of(food("Chicken breast"));
            var expected = List.of(evaluated(foods.get(0)));

            when(foodSearchService.search("chicken")).thenReturn(Optional.of(foods));
            when(ruleEngine.evaluate(Optional.of(foods), req.getPatient()))
                .thenReturn(expected);

            List<EvaluatedFood> result = service.evaluate(req);

            assertThat(result).isEqualTo(expected);
            verify(ruleEngine).evaluate(Optional.of(foods), req.getPatient());
        }

        @Test
        @DisplayName("returns empty list when Optional is empty")
        void returnsEmptyWhenOptionalEmpty() {
            when(foodSearchService.search("xyz")).thenReturn(Optional.empty());

            List<EvaluatedFood> result = service.evaluate(request("xyz"));

            assertThat(result).isEmpty();
            verifyNoInteractions(ruleEngine);
        }

        @Test
        @DisplayName("delegates to ruleEngine even when food list inside Optional is empty")
        void delegatesWhenFoodListEmpty() {
            var req = request("zzz");
            when(foodSearchService.search("zzz")).thenReturn(Optional.of(List.of()));
            when(ruleEngine.evaluate(Optional.of(List.of()), req.getPatient()))
                .thenReturn(List.of());

            List<EvaluatedFood> result = service.evaluate(req);

            assertThat(result).isEmpty();
            verify(ruleEngine).evaluate(Optional.of(List.of()), req.getPatient());
        }

        @Test
        @DisplayName("calls foodSearchService with the query from request")
        void usesQueryFromRequest() {
            when(foodSearchService.search("salmon")).thenReturn(Optional.empty());

            service.evaluate(request("salmon"));

            verify(foodSearchService).search("salmon");
        }
    }
}
