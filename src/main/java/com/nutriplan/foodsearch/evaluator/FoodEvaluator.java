package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.model.EvaluatedFood;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.model.PatientContext;
import com.nutriplan.foodsearch.model.Verdict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Evaluates a list of foods against a patient's merged dietary constraints
 * and returns each food annotated with a suitability verdict and reasons.
 *
 * <h3>Verdict logic per nutrient</h3>
 * <ul>
 *   <li>VIOLATION — value exceeds max, or falls below min</li>
 *   <li>WARNING   — value is within 10% of the max limit (approaching)</li>
 *   <li>SAFE      — value is comfortably within all limits</li>
 * </ul>
 *
 * The food's overall verdict is the worst of all per-nutrient verdicts.
 *
 * <h3>Allergen flagging</h3>
 * Independently of nutrients, foods are checked for allergen keywords in the name.
 * A flagged allergen does not affect the verdict — it is surfaced separately so the
 * dietitian can make the call.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FoodEvaluator {

    /** Warning threshold — within this fraction of max is a WARNING. */
    private static final double WARNING_THRESHOLD = 0.10;

    /**
     * Known allergen keywords per allergen ID.
     * Checked as case-insensitive substrings against the food name.
     */
    private static final Map<String, List<String>> ALLERGEN_KEYWORDS = Map.of(
        "peanut",    List.of("peanut", "groundnut"),
        "tree_nut",  List.of("almond", "cashew", "walnut", "pecan", "hazelnut", "pistachio"),
        "dairy",     List.of("milk", "cheese", "butter", "cream", "yogurt", "whey", "lactose"),
        "egg",       List.of("egg"),
        "soy",       List.of("soy", "soya", "tofu", "edamame"),
        "wheat",     List.of("wheat", "bread", "flour", "pasta", "semolina", "gluten")
    );

    /**
     * Evaluates all foods against the patient's merged constraints.
     *
     * @param foods             Foods returned by FoodSearchService
     * @param mergedConstraints Resolved constraints from ConstraintMerger
     * @param patient           Patient context (used for allergen IDs)
     * @return Foods annotated with verdict, reasons, and allergen flags
     */
    public List<EvaluatedFood> evaluate(
        List<Food> foods,
        List<NutrientConstraint> mergedConstraints,
        PatientContext patient
    ) {
        return foods.stream()
            .map(food -> evaluateOne(food, mergedConstraints, patient))
            .toList();
    }

    // ── private: single food evaluation ───────────────────────────────────

    private EvaluatedFood evaluateOne(
        Food food,
        List<NutrientConstraint> constraints,
        PatientContext patient
    ) {
        Verdict overallVerdict = Verdict.SAFE;
        List<String> reasons = new ArrayList<>();

        for (NutrientConstraint constraint : constraints) {
            double value = getNutrientValue(food, constraint.getNutrient());
            var result = evaluateNutrient(value, constraint);

            if (result.verdict() != Verdict.SAFE) {
                overallVerdict = overallVerdict.worst(result.verdict());
                reasons.add(result.reason());
            }
        }

        var allergenResult = checkAllergens(food, patient);

        return EvaluatedFood.builder()
            .food(food)
            .verdict(overallVerdict)
            .reasons(List.copyOf(reasons))
            .allergenFlagged(allergenResult.flagged())
            .flaggedAllergens(allergenResult.flaggedIds())
            .build();
    }

    /**
     * Evaluates a single nutrient value against a constraint.
     * Returns the verdict and a human-readable reason if not SAFE.
     */
    private NutrientResult evaluateNutrient(double value, NutrientConstraint constraint) {
        String nutrientLabel = constraint.getLabel();
        String unit = unitFor(constraint.getNutrient());

        // Check max (upper limit)
        if (constraint.getMax() != null) {
            double max = constraint.getMax();
            if (value > max) {
                return new NutrientResult(
                    Verdict.VIOLATION,
                    String.format("%s %.1f%s exceeds limit of %.0f%s (%s)",
                        constraint.getNutrient(), value, unit, max, unit, nutrientLabel)
                );
            }
            if (value > max * (1 - WARNING_THRESHOLD)) {
                return new NutrientResult(
                    Verdict.WARNING,
                    String.format("%s %.1f%s is approaching limit of %.0f%s (%s)",
                        constraint.getNutrient(), value, unit, max, unit, nutrientLabel)
                );
            }
        }

        // Check min (lower limit)
        if (constraint.getMin() != null) {
            double min = constraint.getMin();
            if (value < min) {
                return new NutrientResult(
                    Verdict.VIOLATION,
                    String.format("%s %.1f%s is below required minimum of %.1f%s (%s)",
                        constraint.getNutrient(), value, unit, min, unit, nutrientLabel)
                );
            }
        }

        return new NutrientResult(Verdict.SAFE, null);
    }

    /**
     * Reads a nutrient field value from a Food by field name via reflection.
     * Returns 0.0 if the field doesn't exist (defensive — registry and Food must stay in sync).
     */
    private double getNutrientValue(Food food, String fieldName) {
        try {
            Field field = Food.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object val = field.get(food);
            return val instanceof Number n ? n.doubleValue() : 0.0;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.warn("Nutrient field '{}' not found on Food — check ConditionConstraintRegistry", fieldName);
            return 0.0;
        }
    }

    private AllergenResult checkAllergens(Food food, PatientContext patient) {
        if (patient.getAllergies() == null || patient.getAllergies().isEmpty()) {
            return new AllergenResult(false, List.of());
        }

        String nameLower = food.getName().toLowerCase();
        List<String> flagged = new ArrayList<>();

        for (String allergyId : patient.getAllergies()) {
            var keywords = ALLERGEN_KEYWORDS.getOrDefault(allergyId, List.of(allergyId));
            boolean matched = keywords.stream().anyMatch(nameLower::contains);
            if (matched) flagged.add(allergyId);
        }

        return new AllergenResult(!flagged.isEmpty(), List.copyOf(flagged));
    }

    private String unitFor(String nutrient) {
        if (nutrient.endsWith("Mg")) return "mg";
        if (nutrient.endsWith("G"))  return "g";
        if (nutrient.endsWith("Kcal")) return "kcal";
        return "";
    }

    // ── result records ─────────────────────────────────────────────────────

    private record NutrientResult(Verdict verdict, String reason) {}
    private record AllergenResult(boolean flagged, List<String> flaggedIds) {}
}
