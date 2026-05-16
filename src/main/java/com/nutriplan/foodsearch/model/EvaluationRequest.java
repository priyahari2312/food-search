package com.nutriplan.foodsearch.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "Request body for POST /api/foods/evaluate")
public class EvaluationRequest {

    @NotBlank
    @Size(min = 2, message = "query must be at least 2 characters")
    @Schema(
            description = "Food name to search for. Minimum 2 characters.",
            example = "chicken",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String query;

    @NotNull
    @Valid
    @Schema(
            description = "Patient clinical context used to resolve and merge dietary constraints",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private PatientContext patient;
}
