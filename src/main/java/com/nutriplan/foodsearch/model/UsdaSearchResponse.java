package com.nutriplan.foodsearch.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UsdaSearchResponse {
    private List<UsdaFoodItem> foods;
    private int totalHits;
}