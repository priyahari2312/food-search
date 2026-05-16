package com.nutriplan.foodsearch.controller;

import com.nutriplan.foodsearch.model.EvaluatedFood;
import com.nutriplan.foodsearch.model.EvaluationRequest;
import com.nutriplan.foodsearch.service.FoodEvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
@RequiredArgsConstructor
@Tag(
        name = "Food evaluation",
        description = """
        Evaluate foods against patient dietary constraints.
        Merges constraints from multiple conditions (strictest limit wins)
        and returns a SAFE / WARNING / VIOLATION verdict per food.
        """
)
public class FoodEvaluationController {

    private final FoodEvaluationService foodEvaluationService;

    // ── POST /api/foods/evaluate ──────────────────────────────────────────

    @Operation(
            summary = "Evaluate foods for a patient",
            description = """
            Searches for foods matching the query and evaluates each one
            against the patient's merged dietary constraints.

            ### Verdict rules
            | Verdict | Condition |
            |---------|-----------|
            | `SAFE` | All nutrients within limits |
            | `WARNING` | At least one nutrient within 10% of its limit |
            | `VIOLATION` | At least one nutrient exceeds a hard limit |

            ### Constraint merging
            When a patient has multiple conditions (e.g. Type 2 Diabetes + CKD Stage 3),
            constraints are merged per nutrient — **the strictest limit wins**.

            Example: sodium limit is 575mg for diabetes, 375mg for CKD → merged limit is 375mg.

            ### Allergen flagging
            Foods containing allergen keywords in their name are flagged independently
            of the nutrient verdict. A SAFE food can still be allergen-flagged.
            """,
            security = @SecurityRequirement(name = "X-API-Key")
    )
    @RequestBody(
            description = "Food search query plus patient context",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = EvaluationRequest.class),
                    examples = {
                            @ExampleObject(
                                    name = "Diabetes + CKD patient searching for chicken",
                                    value = """
                        {
                          "query": "chicken",
                          "patient": {
                            "conditions": ["type_2_diabetes", "ckd_stage_3"],
                            "weightKg": 72.0,
                            "allergies": ["peanut"]
                          }
                        }
                        """
                            ),
                            @ExampleObject(
                                    name = "Diabetes-only patient searching for pasta",
                                    value = """
                        {
                          "query": "pasta",
                          "patient": {
                            "conditions": ["type_2_diabetes"],
                            "weightKg": 80.0,
                            "allergies": []
                          }
                        }
                        """
                            )
                    }
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Evaluation complete — list may be empty if no foods found",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = EvaluatedFood.class)),
                            examples = @ExampleObject(
                                    name = "mixed results",
                                    value = """
                        [
                          {
                            "food": {
                              "id": "171705",
                              "name": "Chicken breast, raw",
                              "caloriesKcal": 120.0,
                              "proteinG": 22.5,
                              "fatG": 2.6,
                              "carbsG": 0.0,
                              "fiberG": 0.0,
                              "sodiumMg": 74.0,
                              "potassiumMg": 220.0,
                              "phosphorusMg": 150.0
                            },
                            "verdict": "SAFE",
                            "reasons": [],
                            "allergenFlagged": false,
                            "flaggedAllergens": []
                          },
                          {
                            "food": {
                              "id": "173688",
                              "name": "Chicken salt brine, marinated",
                              "caloriesKcal": 145.0,
                              "proteinG": 19.0,
                              "fatG": 6.5,
                              "carbsG": 1.0,
                              "fiberG": 0.0,
                              "sodiumMg": 480.0,
                              "potassiumMg": 420.0,
                              "phosphorusMg": 240.0
                            },
                            "verdict": "VIOLATION",
                            "reasons": [
                              "sodiumMg 480.0mg exceeds limit of 375mg (CKD sodium)",
                              "potassiumMg 420.0mg exceeds limit of 500mg (CKD potassium)"
                            ],
                            "allergenFlagged": false,
                            "flaggedAllergens": []
                          }
                        ]
                        """
                            )
                    )
            ),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/400"),
            @ApiResponse(responseCode = "422", ref = "#/components/responses/422"),
            @ApiResponse(responseCode = "429", ref = "#/components/responses/429"),
            @ApiResponse(responseCode = "502", ref = "#/components/responses/502"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/503")
    })
    @PostMapping("/evaluate")
    public ResponseEntity<List<EvaluatedFood>> evaluate(
            @Valid @org.springframework.web.bind.annotation.RequestBody
            EvaluationRequest request) {
        return ResponseEntity.ok(foodEvaluationService.evaluate(request));
    }
}
