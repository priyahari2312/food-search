package com.nutriplan.foodsearch.dto;

import com.nutriplan.foodsearch.evaluator.ConditionId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "Patient clinical context — conditions, weight, and allergens")
public class PatientContext {

    @NotNull
    @Schema(
        description = """
            List of condition IDs. Each must be a registered ConditionId enum value.
            When multiple conditions are supplied, constraints are merged —
            the strictest limit per nutrient wins.
            """,
        example = "[\"type_2_diabetes\", \"ckd_stage_3\"]"
    )
    private List<ConditionId> conditions;   // ← was List<String>

    @Positive
    @Schema(
        description = "Patient body weight in kg. Used to resolve per-kg limits (e.g. CKD protein: 0.8g/kg).",
        example = "72.0",
        minimum = "1",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private double weightKg;

    @NotNull
    @Schema(
        description = "Allergen IDs to flag in food names.",
        example = "[\"peanut\", \"dairy\"]",
        allowableValues = {"peanut", "tree_nut", "dairy", "egg", "soy", "wheat"}
    )
    private List<String> allergies;
}
