package com.nutriplan.foodsearch.service;

import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.EvaluationRequest;

import java.util.List;

/**
 * Orchestrates the food evaluation pipeline:
 *
 * <pre>
 *   1. Search foods from USDA (cached via FoodSearchService)
 *   2. Merge patient constraints via ConstraintMerger (strictest wins)
 *   3. Evaluate each food via FoodEvaluator → verdict + reasons
 * </pre>
 */


public interface FoodEvaluationService {
        List<EvaluatedFood> evaluate(EvaluationRequest request);
}
