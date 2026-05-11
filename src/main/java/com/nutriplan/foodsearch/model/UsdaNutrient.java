package com.nutriplan.foodsearch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UsdaNutrient {
    private int nutrientId;
    private String nutrientName;
    private double value;
    private String unitName;
}