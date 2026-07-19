package com.hengshi.calorie;

import java.util.LinkedHashMap;
import java.util.Map;

public class SugarSummary {
    public double totalSugar;
    public double estimatedAbsorbed;
    public final Map<String, Double> amountByType = new LinkedHashMap<>();
    public final Map<String, Double> absorbedByType = new LinkedHashMap<>();
}
