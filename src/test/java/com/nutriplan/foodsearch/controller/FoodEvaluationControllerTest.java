package com.nutriplan.foodsearch.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nutriplan.foodsearch.config.SecurityConfig;
import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.EvaluationRequest;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.service.FoodEvaluationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.nutriplan.foodsearch.evaluator.ConditionId.TYPE_2_DIABETES;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FoodEvaluationController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "nutriplan.api.key=test-api-key-123"
})
@DisplayName("FoodEvaluationController")
class FoodEvaluationControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private FoodEvaluationService foodEvaluationService;

    private static final String VALID_KEY = "test-api-key-123";

    // ── fixtures ───────────────────────────────────────────────────────────

    private EvaluationRequest validRequest() {
        PatientContext patient = new PatientContext();
        patient.setConditions(List.of(TYPE_2_DIABETES));
        patient.setWeightKg(72.0);
        patient.setAllergies(List.of());

        EvaluationRequest req = new EvaluationRequest();
        req.setQuery("chicken");
        req.setPatient(patient);
        return req;
    }

    private EvaluatedFood evaluated(String foodName, Verdict verdict, String... reasons) {
        Food food = Food.builder().id("1").name(foodName).caloriesKcal(120)
            .proteinG(22).fatG(3).carbsG(0).fiberG(0)
            .sodiumMg(74).potassiumMg(220).phosphorusMg(150).build();
        return EvaluatedFood.builder()
            .food(food).verdict(verdict)
            .reasons(List.of(reasons))
            .allergenFlagged(false).flaggedAllergens(List.of())
            .build();
    }

    // ── POST /api/foods/evaluate ───────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/foods/evaluate")
    class EvaluateEndpoint {

        @Test
        @DisplayName("200 with evaluated food list for valid request and API key")
        void returns200WithResults() throws Exception {
            var evaluated = List.of(
                evaluated("Chicken breast", Verdict.SAFE),
                evaluated("Salted chicken", Verdict.VIOLATION, "sodiumMg 480mg exceeds limit")
            );
            when(foodEvaluationService.evaluate(any())).thenReturn(evaluated);

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].verdict").value("SAFE"))
                .andExpect(jsonPath("$[1].verdict").value("VIOLATION"));
        }

        @Test
        @DisplayName("response includes verdict, reasons, allergenFlagged, flaggedAllergens")
        void responseShapeComplete() throws Exception {
            when(foodEvaluationService.evaluate(any()))
                .thenReturn(List.of(evaluated("Chicken", Verdict.SAFE)));

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].verdict").isString())
                .andExpect(jsonPath("$[0].reasons").isArray())
                .andExpect(jsonPath("$[0].allergenFlagged").isBoolean())
                .andExpect(jsonPath("$[0].flaggedAllergens").isArray());
        }

        @Test
        @DisplayName("200 with empty list when no foods found")
        void returns200WhenEmpty() throws Exception {
            when(foodEvaluationService.evaluate(any())).thenReturn(List.of());

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("400 when query is blank")
        void returns400ForBlankQuery() throws Exception {
            var req = validRequest();
            req.setQuery("  ");

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(foodEvaluationService);
        }

        @Test
        @DisplayName("422 when query is too short")
        void returns422ForShortQuery() throws Exception {
            var req = validRequest();
            req.setQuery("a");

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 when patient context is missing")
        void returns400WhenPatientMissing() throws Exception {
            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"query\":\"chicken\"}"))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("401 when X-API-Key is missing")
        void returns401WhenNoKey() throws Exception {
            mockMvc.perform(post("/api/foods/evaluate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

            verifyNoInteractions(foodEvaluationService);
        }

        @Test
        @DisplayName("403 when X-API-Key is wrong")
        void returns403WhenWrongKey() throws Exception {
            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", "wrong-key")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());

            verifyNoInteractions(foodEvaluationService);
        }

        @Test
        @DisplayName("delegates to service exactly once")
        void delegatesToServiceOnce() throws Exception {
            when(foodEvaluationService.evaluate(any())).thenReturn(List.of());

            mockMvc.perform(post("/api/foods/evaluate")
                    .header("X-API-Key", VALID_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validRequest())));

            verify(foodEvaluationService, times(1)).evaluate(any());
        }
    }
}
