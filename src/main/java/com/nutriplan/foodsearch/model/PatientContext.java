package com.nutriplan.foodsearch.model;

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
            List of condition IDs. Each must be a registered condition in the
            ConditionConstraintRegistry. When multiple conditions are supplied,
            constraints are merged — the strictest limit per nutrient wins.
            """,
            example = "[\"type_2_diabetes\", \"ckd_stage_3\"]",
            allowableValues = {"type_2_diabetes", "ckd_stage_3"},
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private List<String> conditions;

    @Positive
    @Schema(
            description = "Patient body weight in kilograms. Used to resolve per-kg nutrient limits (e.g. CKD protein: 0.8g/kg).",
            example = "72.0",
            minimum = "1",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private double weightKg;

    @NotNull
    @Schema(
            description = """
            Allergen IDs to flag in food names. Matching is case-insensitive keyword search.
            Supported values: peanut, tree_nut, dairy, egg, soy, wheat.
            Allergen flags are independent of the nutrient verdict.
            """,
            example = "[\"peanut\", \"dairy\"]",
            allowableValues = {"peanut", "tree_nut", "dairy", "egg", "soy", "wheat"}
    )
    private List<String> allergies;
}
