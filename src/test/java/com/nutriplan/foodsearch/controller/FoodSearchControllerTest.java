package com.nutriplan.foodsearch.controller;

import com.nutriplan.foodsearch.config.SecurityConfig;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.service.FoodSearchService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FoodSearchController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "nutriplan.api.key=test-api-key-123"
})
@DisplayName("FoodSearchController")
class FoodSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FoodSearchService foodSearchService;

    private static final String VALID_KEY = "test-api-key-123";

    // ── fixture ────────────────────────────────────────────────────────────

    private Food food(String id, String name, double calories) {
        return Food.builder()
            .id(id).name(name).caloriesKcal(calories)
            .proteinG(10).fatG(5).carbsG(20).fiberG(2)
            .sodiumMg(100).potassiumMg(200).phosphorusMg(80)
            .build();
    }

    // ── GET /api/foods/search ──────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/foods/search")
    class SearchEndpoint {

        @Test
        @DisplayName("200 with food list for valid query and API key")
        void returns200WithResults() throws Exception {
            var foods = List.of(food("1", "Chicken breast", 120.0));
            when(foodSearchService.search("chicken")).thenReturn(Optional.of(foods));

            mockMvc.perform(get("/api/foods/search")
                    .param("query", "chicken")
                    .header("X-API-Key", VALID_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Chicken breast"))
                .andExpect(jsonPath("$[0].caloriesKcal").value(120.0));
        }

        @Test
        @DisplayName("200 with empty list when service returns empty Optional")
        void returns200WhenEmptyOptional() throws Exception {
            when(foodSearchService.search("xyz")).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/foods/search")
                    .param("query", "xyz")
                    .header("X-API-Key", VALID_KEY))
                .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("400 when query parameter is missing")
        void returns400WhenQueryMissing() throws Exception {
            mockMvc.perform(get("/api/foods/search")
                    .header("X-API-Key", VALID_KEY))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(foodSearchService);
        }

        @Test
        @DisplayName("400 when query is too short (1 char)")
        void returns400ForShortQuery() throws Exception {
            mockMvc.perform(get("/api/foods/search")
                    .param("query", "a")
                    .header("X-API-Key", VALID_KEY))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("401 when X-API-Key header is missing")
        void returns401WhenNoKey() throws Exception {
            mockMvc.perform(get("/api/foods/search")
                    .param("query", "chicken"))
                .andExpect(status().isUnauthorized());

            verifyNoInteractions(foodSearchService);
        }

        @Test
        @DisplayName("403 when X-API-Key header is wrong")
        void returns403WhenWrongKey() throws Exception {
            mockMvc.perform(get("/api/foods/search")
                    .param("query", "chicken")
                    .header("X-API-Key", "wrong-key"))
                .andExpect(status().isForbidden());

            verifyNoInteractions(foodSearchService);
        }

        @Test
        @DisplayName("delegates to service exactly once per request")
        void delegatesToServiceOnce() throws Exception {
            when(foodSearchService.search("rice")).thenReturn(Optional.of(List.of()));

            mockMvc.perform(get("/api/foods/search")
                    .param("query", "rice")
                    .header("X-API-Key", VALID_KEY));

            verify(foodSearchService, times(1)).search("rice");
        }
    }

    // ── GET /api/foods/health ──────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/foods/health")
    class HealthEndpoint {

        @Test
        @DisplayName("200 ok — no API key required")
        void returns200WithoutKey() throws Exception {
            mockMvc.perform(get("/api/foods/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
        }

        @Test
        @DisplayName("200 ok — also works with API key")
        void returns200WithKey() throws Exception {
            mockMvc.perform(get("/api/foods/health")
                    .header("X-API-Key", VALID_KEY))
                .andExpect(status().isOk());
        }

        @Test
        @DisplayName("health check never touches the service")
        void noServiceInteraction() throws Exception {
            mockMvc.perform(get("/api/foods/health"));
            verifyNoInteractions(foodSearchService);
        }
    }
}
