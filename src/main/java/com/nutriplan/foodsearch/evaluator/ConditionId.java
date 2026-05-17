package com.nutriplan.foodsearch.evaluator;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Exhaustive enumeration of every clinical condition the middleware supports.
 *
 * <h3>Why an enum?</h3>
 * <ul>
 *   <li><b>Compile-time safety</b> — typos like {@code "type2_diabetes"} become
 *       compile errors, not silent runtime failures.</li>
 *   <li><b>Single source of truth</b> — the wire format ID ({@code type_2_diabetes}),
 *       the display name, and the Java constant live in one place.</li>
 *   <li><b>Exhaustive switch</b> — the compiler warns if a new value is added
 *       but not handled in a switch expression.</li>
 *   <li><b>Swagger</b> — {@code @Schema(enumAsRef = true)} on {@link PatientContext}
 *       generates a proper enum schema in the OpenAPI spec.</li>
 * </ul>
 *
 * <h3>Adding a new condition</h3>
 * <ol>
 *   <li>Add the constant here with its wire ID and display name.</li>
 *   <li>Create a new {@link ClinicalRule} implementation in {@code rules/}.</li>
 *   <li>Done — the engine picks it up automatically.</li>
 * </ol>
 *
 * <h3>JSON serialisation</h3>
 * {@code @JsonValue} / {@code @JsonCreator} ensure the enum serialises as
 * {@code "type_2_diabetes"} (lowercase snake_case), not {@code "TYPE_2_DIABETES"},
 * so the wire format matches the frontend contract.
 */
public enum ConditionId {

    TYPE_2_DIABETES("type_2_diabetes", "Type 2 Diabetes"),
    CKD_STAGE_3    ("ckd_stage_3",     "Chronic Kidney Disease Stage 3");

    private final String id;
    private final String displayName;

    ConditionId(String id, String displayName) {
        this.id          = id;
        this.displayName = displayName;
    }

    /**
     * The wire-format identifier — used in JSON serialisation and
     * as the key in {@link ClinicalRule#getConditionId()}.
     */
    @JsonValue
    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Deserialises from the wire-format string (e.g. {@code "type_2_diabetes"}).
     * Returns {@code null} for unrecognised values so Jackson can report
     * a clean 400 error rather than an opaque {@code InvalidFormatException}.
     *
     * @throws com.fasterxml.jackson.databind.exc.InvalidFormatException
     *         when the value doesn't match any known condition ID
     */
    @JsonCreator
    public static ConditionId fromId(String value) {
        for (ConditionId c : values()) {
            if (c.id.equalsIgnoreCase(value)) return c;
        }
        throw new IllegalArgumentException(
            "Unknown condition id '%s'. Known values: %s"
                .formatted(value, knownIds()));
    }

    /**
     * Returns a comma-separated list of all valid wire IDs.
     * Used in error messages and validation output.
     */
    public static String knownIds() {
        StringBuilder sb = new StringBuilder();
        for (ConditionId c : values()) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(c.id);
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return id;
    }
}
