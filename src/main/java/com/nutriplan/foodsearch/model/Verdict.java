package com.nutriplan.foodsearch.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = """
        Suitability verdict for a food against a patient's merged constraints.
        Severity order: VIOLATION > WARNING > SAFE.
        """,
        enumAsRef = true
)
public enum Verdict {

    @Schema(description = "All nutrients within limits")
    SAFE,

    @Schema(description = "At least one nutrient within 10% of its limit (approaching)")
    WARNING,

    @Schema(description = "At least one nutrient exceeds a hard limit")
    VIOLATION;

    public Verdict worst(Verdict other) {
        return this.ordinal() >= other.ordinal() ? this : other;
    }
}
