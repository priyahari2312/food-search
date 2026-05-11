package com.nutriplan.foodsearch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UsdaFoodItem {
    private long fdcId;
    private String description;
    private String dataType;
    private List<UsdaNutrient> foodNutrients;
}