package com.hengshi.calorie;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

public class ProfileActivity extends Activity {
    private Spinner groupSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        groupSpinner = findViewById(R.id.groupSpinner);
        ArrayAdapter<PopulationGroup> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, PopulationGroup.values());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        groupSpinner.setAdapter(adapter);
        groupSpinner.setSelection(UserProfile.load(this).group.ordinal());

        findViewById(R.id.profileBack).setOnClickListener(v -> finish());
        findViewById(R.id.saveProfileButton).setOnClickListener(v -> save());
    }

    private void save() {
        UserProfile profile = new UserProfile();
        profile.group = PopulationGroup.values()[groupSpinner.getSelectedItemPosition()];
        profile.save(this);
        Toast.makeText(this, "人群设置已保存在本机", Toast.LENGTH_SHORT).show();
        finish();
    }
}
