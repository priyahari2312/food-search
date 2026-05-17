package com.nutriplan.foodsearch.dto;

import com.nutriplan.foodsearch.model.Food;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@Schema(description = "A food item annotated with its suitability verdict for the given patient")
public class EvaluatedFood {

    @Schema(description = "The food and its nutrient values")
    private Food food;

    @Schema(
            description = """
            Overall suitability verdict — worst of all per-nutrient evaluations.
            - `SAFE`: all nutrients within limits
            - `WARNING`: at least one nutrient within 10% of its limit
            - `VIOLATION`: at least one nutrient exceeds a hard limit
            """,
            example = "VIOLATION"
    )
    private Verdict verdict;

    @Schema(
            description = "Human-readable reasons for WARNING or VIOLATION verdicts. Empty list for SAFE foods.",
            example = "[\"sodiumMg 480.0mg exceeds limit of 375mg (CKD sodium)\"]"
    )
    private List<String> reasons;

    @Schema(
            description = "True if the food name contains a keyword matching one of the patient's allergens.",
            example = "false"
    )
    private boolean allergenFlagged;

    @Schema(
            description = "Allergen IDs that triggered the flag. Empty if allergenFlagged is false.",
            example = "[\"peanut\"]"
    )
    private List<String> flaggedAllergens;
}
