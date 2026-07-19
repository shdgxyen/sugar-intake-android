package com.hengshi.calorie;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Food {
    public long id;
    public String name;
    public String category;
    public String notes;
    public double totalSugarPer100g;
    public double estimatedAbsorbablePer100g;
    public int sugarTypeCount;
    public List<SugarComponent> sugars = new ArrayList<>();

    @Override
    public String toString() {
        return String.format(Locale.CHINA, "%s（糖 %.2fg/100g）", name, totalSugarPer100g);
    }
}
