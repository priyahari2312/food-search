package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class FoodEvaluator {

    private static final double WARNING_THRESHOLD = 0.10;

    // 1. Static map binding nutrient fields to their extractors and units to replace reflection
    private static final Map<String, NutrientMeta> NUTRIENT_REGISTRY = Map.of(
            "sodiumMg",     new NutrientMeta(Food::getSodiumMg, "mg"),
            "potassiumMg",  new NutrientMeta(Food::getPotassiumMg, "mg"),
            "carbohydratesG",new NutrientMeta(Food::getCarbsG, "g"),
            "proteinG",     new NutrientMeta(Food::getProteinG, "g"),
            "caloriesKcal", new NutrientMeta(Food::getCaloriesKcal, "kcal")
            // Add all other fields mapped by your ConditionConstraintRegistry here
    );

    private static final Map<String, List<String>> ALLERGEN_KEYWORDS = Map.of(
            "peanut",    List.of("peanut", "groundnut"),
            "tree_nut",  List.of("almond", "cashew", "walnut", "pecan", "hazelnut", "pistachio"),
            "dairy",     List.of("milk", "cheese", "butter", "cream", "yogurt", "whey", "lactose"),
            "egg",       List.of("egg"),
            "soy",       List.of("soy", "soya", "tofu", "edamame"),
            "wheat",     List.of("wheat", "bread", "flour", "pasta", "semolina", "gluten")
    );

    public List<EvaluatedFood> evaluate(
            List<Food> foods,
            List<NutrientConstraint> mergedConstraints,
            PatientContext patient
    ) {
        return foods.stream()
                .map(food -> evaluateOne(food, mergedConstraints, patient))
                .toList();
    }

    private EvaluatedFood evaluateOne(
            Food food,
            List<NutrientConstraint> constraints,
            PatientContext patient
    ) {
        Verdict overallVerdict = Verdict.SAFE;
        List<String> reasons = new ArrayList<>();

        for (NutrientConstraint constraint : constraints) {
            NutrientMeta meta = NUTRIENT_REGISTRY.get(constraint.getNutrient());

            if (meta == null) {
                log.warn("Nutrient key '{}' is missing from FoodEvaluator registry.", constraint.getNutrient());
                continue;
            }

            double value = meta.extractor().apply(food);
            var result = evaluateNutrient(value, constraint, meta.unit());

            if (result.verdict() != Verdict.SAFE) {
                overallVerdict = overallVerdict.worst(result.verdict());
                reasons.add(result.reason());
            }

        }

        var allergenResult = checkAllergens(food, patient);
        if (allergenResult.flagged()) {
            overallVerdict = overallVerdict.worst(Verdict.VIOLATION); // or a custom Allergen Verdict level
            reasons.add("Allergen flagged: " + String.join(", ", allergenResult.flaggedIds()));
        }

        return EvaluatedFood.builder()
                .food(food)
                .verdict(overallVerdict)
                .reasons(List.copyOf(reasons))
                .allergenFlagged(allergenResult.flagged())
                .flaggedAllergens(allergenResult.flaggedIds())
                .build();
    }

    private NutrientResult evaluateNutrient(double value, NutrientConstraint constraint, String unit) {
        String nutrientLabel = constraint.getLabel();
        String nutrientKey = constraint.getNutrient();

        // Check max boundary conditions
        if (constraint.getMax() != null) {
            double max = constraint.getMax();
            if (value > max) {
                return new NutrientResult(
                        Verdict.VIOLATION,
                        String.format("%s %.1f%s exceeds limit of %.0f%s (%s)",
                                nutrientLabel, value, unit, max, unit, nutrientLabel)
                );
            }
            if (value > max * (1 - WARNING_THRESHOLD)) {
                return new NutrientResult(
                        Verdict.WARNING,
                        String.format("%s %.1f%s is approaching limit of %.0f%s (%s)",
                                nutrientLabel, value, unit, max, unit, nutrientLabel)
                );
            }
        }

        // Check min boundary conditions
        if (constraint.getMin() != null) {
            double min = constraint.getMin();
            if (value < min) {
                return new NutrientResult(
                        Verdict.VIOLATION,
                        String.format("%s %.1f%s is below required minimum of %.1f%s (%s)",
                                nutrientLabel, value, unit, min, unit, nutrientLabel)
                );
            }
        }

        return new NutrientResult(Verdict.SAFE, null);
    }

    private AllergenResult checkAllergens(Food food, PatientContext patient) {
        if (patient.getAllergies() == null || patient.getAllergies().isEmpty()) {
            return new AllergenResult(false, List.of());
        }

        String nameLower = food.getName().toLowerCase();
        List<String> flagged = new ArrayList<>();

        for (String allergyId : patient.getAllergies()) {
            var keywords = ALLERGEN_KEYWORDS.getOrDefault(allergyId, List.of(allergyId));
            boolean matched = keywords.stream().anyMatch(keyword ->
                    // Ensures match occurs as a distinct, complete word boundary
                    nameLower.matches(".*\\b" + Pattern.quote(keyword) + "\\b.*")
            );
            if (matched) flagged.add(allergyId);
        }

        return new AllergenResult(!flagged.isEmpty(), List.copyOf(flagged));
    }

    // Helper records for metadata categorization
    private record NutrientMeta(Function<Food, Double> extractor, String unit) {}
    private record NutrientResult(Verdict verdict, String reason) {}
    private record AllergenResult(boolean flagged, List<String> flaggedIds) {}
}