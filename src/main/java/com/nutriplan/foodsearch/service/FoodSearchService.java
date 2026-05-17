package com.nutriplan.foodsearch.service;

import com.nutriplan.foodsearch.client.UsdaApiClient;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.model.UsdaFoodItem;
import com.nutriplan.foodsearch.model.UsdaNutrient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;


public interface FoodSearchService {
    Optional<List<Food>> search(String query);

}