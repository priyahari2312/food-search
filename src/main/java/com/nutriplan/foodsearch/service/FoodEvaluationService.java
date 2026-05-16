package com.nutriplan.foodsearch.service;

import com.nutriplan.foodsearch.evaluator.ConstraintMerger;
import com.nutriplan.foodsearch.evaluator.FoodEvaluator;
import com.nutriplan.foodsearch.model.EvaluatedFood;
import com.nutriplan.foodsearch.model.EvaluationRequest;
import com.nutriplan.foodsearch.model.Food;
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
public class FoodEvaluationService {

    private final FoodSearchService foodSearchService;
    private final ConstraintMerger constraintMerger;
    private final FoodEvaluator foodEvaluator;

    /**
     * Runs the full evaluation pipeline for the given request.
     *
     * @param request Contains query string + patient context
     * @return Foods annotated with verdict, reasons, and allergen flags
     */
    public List<EvaluatedFood> evaluate(EvaluationRequest request) {
        log.debug("Evaluating foods for query='{}' patient conditions={}",
            request.getQuery(), request.getPatient().getConditions());

        // Step 1: fetch foods (benefits from Redis cache on FoodSearchService.search)
        Optional<List<Food>> foods = foodSearchService.search(request.getQuery());

        if (foods.isEmpty()) {
            log.debug("No foods found for query '{}'", request.getQuery());
            return List.of();
        }

        // Step 2: merge constraints — one set of strictest limits per nutrient
        var mergedConstraints = constraintMerger.merge(request.getPatient());

        log.debug("Merged {} constraints for {} conditions",
            mergedConstraints.size(), request.getPatient().getConditions().size());

        // Step 3: evaluate each food
        return foodEvaluator.evaluate(foods.get(), mergedConstraints, request.getPatient());
    }
}
