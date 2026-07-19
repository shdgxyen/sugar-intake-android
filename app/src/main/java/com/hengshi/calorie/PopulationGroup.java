package com.hengshi.calorie;

public enum PopulationGroup {
    GENERAL("日常健康", "记录食品含糖量、糖种类与预计吸收量"),
    FITNESS("健身人群", "观察训练饮食中的糖来源与糖种类"),
    DIABETES("糖尿病患者", "重点查看每餐糖组成与预计吸收量"),
    PREGNANT("孕期人群", "记录食品糖组成，不提供医疗控制目标"),
    LACTATION("哺乳期人群", "观察饮食中的糖来源和每日变化"),
    SENIOR("中老年人群", "用更清晰的方式记录食品糖含量");

    public final String displayName;
    public final String description;

    PopulationGroup(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public static PopulationGroup fromName(String value) {
        if (value == null) return GENERAL;
        try {
            return valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return GENERAL;
        }
    }

    @Override
    public String toString() {
        return displayName;
    }
}
