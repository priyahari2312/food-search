package com.nutriplan.foodsearch.model;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

@Data
@Builder
public class Food implements Serializable {
    private String id;
    private String name;
    private double caloriesKcal;
    private double carbsG;
    private double proteinG;
    private double fatG;
    private double fiberG;
    private double sodiumMg;
    private double potassiumMg;
    private double phosphorusMg;
}