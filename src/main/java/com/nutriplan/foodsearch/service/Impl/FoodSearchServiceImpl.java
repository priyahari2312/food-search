package com.nutriplan.foodsearch.service.Impl;

import com.nutriplan.foodsearch.client.UsdaApiClient;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.model.UsdaFoodItem;
import com.nutriplan.foodsearch.model.UsdaNutrient;
import com.nutriplan.foodsearch.service.FoodSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FoodSearchServiceImpl implements FoodSearchService {

    private final UsdaApiClient usdaApiClient;

    // Nutrient IDs from USDA FoodData Central
    private static final Map<String, Integer> NUTRIENT_IDS = Map.of(
            "calories",    1008,
            "protein",     1003,
            "fat",         1004,
            "carbs",       1005,
            "fiber",       1079,
            "sodium",      1093,
            "potassium",   1092,
            "phosphorus",  1091
    );

    @Override
    @Cacheable(value = "food-search", key = "#query.toLowerCase().trim()")
    public Optional<List<Food>> search(String query) {
        log.debug("Cache miss — fetching from USDA for: {}", query);

        var response = usdaApiClient.search(query);

        Optional<List<Food>> foodList = Optional.of(Optional.ofNullable(response.getFoods())
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToFood)
                .toList());
        return foodList;
    }

    private Food mapToFood(UsdaFoodItem item) {
        var nutrients = item.getFoodNutrients();
        return Food.builder()
                .id(String.valueOf(item.getFdcId()))
                .name(item.getDescription())
                .caloriesKcal(extractNutrient(nutrients, NUTRIENT_IDS.get("calories")))
                .proteinG(extractNutrient(nutrients, NUTRIENT_IDS.get("protein")))
                .fatG(extractNutrient(nutrients, NUTRIENT_IDS.get("fat")))
                .carbsG(extractNutrient(nutrients, NUTRIENT_IDS.get("carbs")))
                .fiberG(extractNutrient(nutrients, NUTRIENT_IDS.get("fiber")))
                .sodiumMg(extractNutrient(nutrients, NUTRIENT_IDS.get("sodium")))
                .potassiumMg(extractNutrient(nutrients, NUTRIENT_IDS.get("potassium")))
                .phosphorusMg(extractNutrient(nutrients, NUTRIENT_IDS.get("phosphorus")))
                .build();
    }

    private double extractNutrient(List<UsdaNutrient> nutrients, int id) {
        if (nutrients == null) return 0.0;
        return nutrients.stream()
                .filter(n -> n.getNutrientId() == id)
                .mapToDouble(UsdaNutrient::getValue)
                .findFirst()
                .orElse(0.0);
    }
}