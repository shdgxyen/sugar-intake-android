package com.hengshi.calorie;

public class SugarComponent {
    public long id;
    public long foodId;
    public String sugarType;
    public double contentPer100g;
    /** 0.0–1.0；来自用户后续提供的数据库，不由应用猜测。 */
    public double absorptionRate;
    public String notes;

    public SugarComponent() { }

    public SugarComponent(String sugarType, double contentPer100g, double absorptionRate) {
        this.sugarType = sugarType;
        this.contentPer100g = contentPer100g;
        this.absorptionRate = absorptionRate;
        this.notes = "";
    }

    public double estimatedAbsorbablePer100g() {
        return contentPer100g * absorptionRate;
    }
}
