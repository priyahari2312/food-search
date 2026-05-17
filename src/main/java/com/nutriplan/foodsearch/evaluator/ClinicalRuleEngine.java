package com.nutriplan.foodsearch.evaluator;

import com.nutriplan.foodsearch.dto.EvaluatedFood;
import com.nutriplan.foodsearch.dto.EvaluationResult;
import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.dto.PatientContext;
import com.nutriplan.foodsearch.dto.Verdict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Applies all applicable {@link ClinicalRule} beans to a list of foods.
 *
 * <p>Now that {@link PatientContext#getConditions()} returns
 * {@code List<ConditionId>}, the "unknown condition" warning path is
 * compile-time checked — only valid enum values can arrive here.
 * The warning is kept for defence-in-depth (e.g. a rule missing its
 * {@code @Component} annotation).
 */
@Slf4j
@Component
public class ClinicalRuleEngine {

    private final List<ClinicalRule> allRules;

    public ClinicalRuleEngine(List<ClinicalRule> allRules) {
        this.allRules = allRules;
        log.info("ClinicalRuleEngine initialised with {} rule(s): {}",
                allRules.size(),
                allRules.stream().map(r -> r.getConditionId().getId()).toList());
    }

    public List<EvaluatedFood> evaluate(Optional<List<Food>> foods, PatientContext patient) {
        List<ClinicalRule> applicable = applicableRules(patient);
        warnOnUnhandledConditions(patient, applicable);

        return foods.orElse(List.of())   // unwrap Optional → empty list if absent
                .stream()                // stream over List<Food>
                .map(food -> evaluateOne(food, applicable, patient))
                .toList();
    }

    // ── private ────────────────────────────────────────────────────────────

    private EvaluatedFood evaluateOne(
            Food food,
            List<ClinicalRule> applicable,
            PatientContext patient) {

        List<EvaluationResult> results = applicable.stream()
                .map(rule -> rule.evaluate(food, patient))
                .toList();

        Verdict finalVerdict = results.stream()
                .map(EvaluationResult::getVerdict)
                .reduce(Verdict.SAFE, Verdict::worst);

        List<String> allReasons = results.stream()
                .flatMap(r -> r.getReasons().stream())
                .toList();

        var allergenResult = checkAllergens(food, patient);

        return EvaluatedFood.builder()
                .food(food)
                .verdict(finalVerdict)
                .reasons(allReasons)
                .allergenFlagged(allergenResult.flagged())
                .flaggedAllergens(allergenResult.flaggedIds())
                .build();
    }

    private List<ClinicalRule> applicableRules(PatientContext patient) {
        return allRules.stream()
                .filter(rule -> rule.isApplicable(patient))
                .toList();
    }

    /**
     * Warns if a patient has a valid {@link ConditionId} but no rule bean
     * handles it — e.g. a rule class missing its {@code @Component} annotation.
     */
    private void warnOnUnhandledConditions(
            PatientContext patient,
            List<ClinicalRule> applicable) {

        Set<ConditionId> handledIds = applicable.stream()
                .map(ClinicalRule::getConditionId)
                .collect(Collectors.toSet());

        patient.getConditions().stream()
                .filter(id -> !handledIds.contains(id))
                .forEach(id -> log.warn(
                        "No ClinicalRule bean registered for condition '{}' — " +
                                "check that the rule class has @Component", id.getId()));
    }

    // ── allergen detection ─────────────────────────────────────────────────

    private static final Map<String, List<String>> ALLERGEN_KEYWORDS = Map.of(
            "peanut",   List.of("peanut", "groundnut"),
            "tree_nut", List.of("almond", "cashew", "walnut", "pecan", "hazelnut", "pistachio"),
            "dairy",    List.of("milk", "cheese", "butter", "cream", "yogurt", "whey", "lactose"),
            "egg",      List.of("egg"),
            "soy",      List.of("soy", "soya", "tofu", "edamame"),
            "wheat",    List.of("wheat", "bread", "flour", "pasta", "semolina", "gluten")
    );

    private AllergenResult checkAllergens(Food food, PatientContext patient) {
        if (patient.getAllergies() == null || patient.getAllergies().isEmpty()) {
            return new AllergenResult(false, List.of());
        }
        String nameLower = food.getName().toLowerCase();
        List<String> flagged = new ArrayList<>();
        for (String allergyId : patient.getAllergies()) {
            var keywords = ALLERGEN_KEYWORDS.getOrDefault(allergyId, List.of(allergyId));
            if (keywords.stream().anyMatch(nameLower::contains)) {
                flagged.add(allergyId);
            }
        }
        return new AllergenResult(!flagged.isEmpty(), List.copyOf(flagged));
    }

    private record AllergenResult(boolean flagged, List<String> flaggedIds) {}
}
