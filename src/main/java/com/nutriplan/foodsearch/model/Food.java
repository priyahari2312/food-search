package com.nutriplan.foodsearch.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

@Data
@Builder(toBuilder = true)
@Schema(description = "A food item with nutrient values per 100g serving from USDA FoodData Central")
public class Food implements Serializable {

    @Schema(description = "USDA FDC ID as string", example = "171705")
    private String id;

    @Schema(description = "Full food description from USDA", example = "Chicken, broilers or fryers, breast, meat only, raw")
    private String name;

    @Schema(description = "Energy in kilocalories", example = "120.0")
    private double caloriesKcal;

    @Schema(description = "Total protein in grams", example = "22.5")
    private double proteinG;

    @Schema(description = "Total fat in grams", example = "2.6")
    private double fatG;

    @Schema(description = "Total carbohydrates in grams", example = "0.0")
    private double carbsG;

    @Schema(description = "Dietary fibre in grams", example = "0.0")
    private double fiberG;

    @Schema(description = "Sodium in milligrams", example = "74.0")
    private double sodiumMg;

    @Schema(description = "Potassium in milligrams", example = "220.0")
    private double potassiumMg;

    @Schema(description = "Phosphorus in milligrams", example = "220.0")
    private double phosphorusMg;
}
