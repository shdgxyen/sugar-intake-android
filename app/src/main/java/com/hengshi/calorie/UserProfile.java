package com.hengshi.calorie;

import android.content.Context;
import android.content.SharedPreferences;

public class UserProfile {
    private static final String PREFS = "hengshi_profile";
    public PopulationGroup group = PopulationGroup.GENERAL;

    public static UserProfile load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        UserProfile profile = new UserProfile();
        profile.group = PopulationGroup.fromName(
                prefs.getString("group", PopulationGroup.GENERAL.name()));
        return profile;
    }

    public void save(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("group", group.name())
                .putBoolean("completed", true)
                .apply();
    }

    public static boolean isCompleted(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("completed", false);
    }

    public static void saveSelectedGroup(Context context, PopulationGroup group) {
        UserProfile profile = new UserProfile();
        profile.group = group;
        profile.save(context);
    }
}
