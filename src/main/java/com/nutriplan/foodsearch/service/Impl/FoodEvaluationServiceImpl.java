package com.nutriplan.foodsearch.service.Impl;

import com.nutriplan.foodsearch.evaluator.ClinicalRuleEngine;
import com.nutriplan.foodsearch.evaluator.FoodEvaluator;
import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.EvaluationRequest;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.service.FoodEvaluationService;
import com.nutriplan.foodsearch.service.FoodSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Orchestrates the food evaluation pipeline:
 *
 * <pre>
 *   1. Search foods from USDA (cached via FoodSearchService)
 *   2. Merge patient constraints via ConstraintMerger (strictest wins)
 *   3. Evaluate each food via FoodEvaluator → verdict + reasons
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FoodEvaluationServiceImpl implements FoodEvaluationService {

    private final FoodSearchService foodSearchService;
    private final ClinicalRuleEngine ruleEngine;
    private final FoodEvaluator foodEvaluator;

    /**
     * Runs the full evaluation pipeline for the given request.
     *
     * @param request Contains query string + patient context
     * @return Foods annotated with verdict, reasons, and allergen flags
     */
    @Override
    public List<EvaluatedFood> evaluate(EvaluationRequest request) {
        log.debug("Evaluating '{}' for conditions {}",
                request.getQuery(), request.getPatient().getConditions());

        Optional<List<Food>> foods = foodSearchService.search(request.getQuery());

        if (foods.isEmpty()) {
            log.debug("No foods found for query '{}'", request.getQuery());
            return List.of();
        }

        return ruleEngine.evaluate(foods, request.getPatient());
    }
}
