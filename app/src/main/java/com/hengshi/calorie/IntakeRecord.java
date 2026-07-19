package com.hengshi.calorie;

import java.util.ArrayList;
import java.util.List;

public class IntakeRecord {
    public long id;
    public long foodId;
    public String foodName;
    public String mealType;
    public double grams;
    public double totalSugar;
    public double estimatedAbsorbed;
    public long createdAt;
    public List<IntakeSugar> sugars = new ArrayList<>();

    public static class IntakeSugar {
        public String sugarType;
        public double amount;
        public double estimatedAbsorbed;
    }
}
