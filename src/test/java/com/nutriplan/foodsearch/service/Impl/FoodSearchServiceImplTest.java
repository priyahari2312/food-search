package com.nutriplan.foodsearch.service.Impl;

import com.nutriplan.foodsearch.client.UsdaApiClient;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.model.UsdaFoodItem;
import com.nutriplan.foodsearch.model.UsdaNutrient;
import com.nutriplan.foodsearch.model.UsdaSearchResponse;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FoodSearchServiceImpl")
class FoodSearchServiceImplTest {

    @Mock
    private UsdaApiClient usdaApiClient;

    @InjectMocks
    private FoodSearchServiceImpl service;

    // ── fixture helpers ────────────────────────────────────────────────────

    private UsdaNutrient nutrient(int id, double value) {
        UsdaNutrient n = new UsdaNutrient();
        n.setNutrientId(id);
        n.setValue(value);
        n.setUnitName("g");
        return n;
    }

    private UsdaFoodItem item(long fdcId, String description, List<UsdaNutrient> nutrients) {
        UsdaFoodItem i = new UsdaFoodItem();
        i.setFdcId(fdcId);
        i.setDescription(description);
        i.setFoodNutrients(nutrients);
        return i;
    }

    private UsdaSearchResponse response(UsdaFoodItem... items) {
        UsdaSearchResponse r = new UsdaSearchResponse();
        r.setFoods(List.of(items));
        r.setTotalHits(items.length);
        return r;
    }

    // ── search() ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("search()")
    class Search {

        @Test
        @DisplayName("returns Optional containing mapped food list on success")
        void returnsOptionalWithFoods() {
            var nutrients = List.of(
                nutrient(1008, 120.0),  // calories
                nutrient(1003, 22.5),   // protein
                nutrient(1004, 2.6),    // fat
                nutrient(1005, 0.0),    // carbs
                nutrient(1079, 0.0),    // fiber
                nutrient(1093, 74.0),   // sodium
                nutrient(1092, 220.0),  // potassium
                nutrient(1091, 220.0)   // phosphorus
            );
            when(usdaApiClient.search("chicken"))
                .thenReturn(response(item(171705L, "Chicken breast, raw", nutrients)));

            Optional<List<Food>> result = service.search("chicken");

            assertThat(result).isPresent();
            assertThat(result.get()).hasSize(1);

            Food food = result.get().get(0);
            assertThat(food.getId()).isEqualTo("171705");
            assertThat(food.getName()).isEqualTo("Chicken breast, raw");
            assertThat(food.getCaloriesKcal()).isEqualTo(120.0);
            assertThat(food.getProteinG()).isEqualTo(22.5);
            assertThat(food.getFatG()).isEqualTo(2.6);
            assertThat(food.getSodiumMg()).isEqualTo(74.0);
            assertThat(food.getPotassiumMg()).isEqualTo(220.0);
            assertThat(food.getPhosphorusMg()).isEqualTo(220.0);
        }

        @Test
        @DisplayName("returns Optional with empty list when USDA returns null foods")
        void returnsEmptyListWhenNullFoods() {
            UsdaSearchResponse r = new UsdaSearchResponse();
            r.setFoods(null);
            when(usdaApiClient.search("xyz")).thenReturn(r);

            Optional<List<Food>> result = service.search("xyz");

            assertThat(result).isPresent();
            assertThat(result.get()).isEmpty();
        }

        @Test
        @DisplayName("returns Optional with empty list when USDA returns no foods")
        void returnsEmptyListWhenNoFoods() {
            when(usdaApiClient.search("xyz")).thenReturn(response());

            Optional<List<Food>> result = service.search("xyz");

            assertThat(result).isPresent();
            assertThat(result.get()).isEmpty();
        }

        @Test
        @DisplayName("missing nutrients default to 0.0")
        void missingNutrientsDefaultToZero() {
            // only calories present
            when(usdaApiClient.search("plain"))
                .thenReturn(response(item(1L, "Plain food", List.of(nutrient(1008, 100.0)))));

            Food food = service.search("plain").get().get(0);

            assertThat(food.getCaloriesKcal()).isEqualTo(100.0);
            assertThat(food.getProteinG()).isZero();
            assertThat(food.getCarbsG()).isZero();
            assertThat(food.getSodiumMg()).isZero();
        }

        @Test
        @DisplayName("null nutrient list on food item handled gracefully")
        void nullNutrientListHandled() {
            when(usdaApiClient.search("empty"))
                .thenReturn(response(item(2L, "Empty food", null)));

            Food food = service.search("empty").get().get(0);

            assertThat(food.getName()).isEqualTo("Empty food");
            assertThat(food.getCaloriesKcal()).isZero();
        }

        @Test
        @DisplayName("multiple foods are mapped preserving order")
        void multipleItemsMappedInOrder() {
            var apple  = item(1L, "Apple",  List.of(nutrient(1008, 52.0)));
            var banana = item(2L, "Banana", List.of(nutrient(1008, 89.0)));
            when(usdaApiClient.search("fruit")).thenReturn(response(apple, banana));

            List<Food> foods = service.search("fruit").get();

            assertThat(foods).extracting(Food::getName)
                .containsExactly("Apple", "Banana");
        }

        @Test
        @DisplayName("fdcId is converted to String id")
        void fdcIdConvertedToString() {
            when(usdaApiClient.search("rice"))
                .thenReturn(response(item(789012L, "White rice", List.of())));

            assertThat(service.search("rice").get().get(0).getId()).isEqualTo("789012");
        }
    }
}
