package com.hengshi.calorie;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioGroup;

public class OnboardingActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (UserProfile.isCompleted(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_onboarding);
        findViewById(R.id.continueButton).setOnClickListener(v -> continueToProfile());
    }

    private void continueToProfile() {
        RadioGroup choices = findViewById(R.id.groupChoices);
        PopulationGroup selected;
        int checkedId = choices.getCheckedRadioButtonId();
        if (checkedId == R.id.groupFitness) selected = PopulationGroup.FITNESS;
        else if (checkedId == R.id.groupDiabetes) selected = PopulationGroup.DIABETES;
        else if (checkedId == R.id.groupPregnant) selected = PopulationGroup.PREGNANT;
        else if (checkedId == R.id.groupLactation) selected = PopulationGroup.LACTATION;
        else if (checkedId == R.id.groupSenior) selected = PopulationGroup.SENIOR;
        else selected = PopulationGroup.GENERAL;

        UserProfile.saveSelectedGroup(this, selected);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }
}
