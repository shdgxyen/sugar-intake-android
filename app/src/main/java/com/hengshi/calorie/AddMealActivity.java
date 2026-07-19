package com.hengshi.calorie;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class AddMealActivity extends Activity {
    private DatabaseHelper database;
    private List<Food> foods;
    private List<SugarComponent> selectedSugars;
    private Spinner foodSpinner;
    private Spinner mealTypeSpinner;
    private EditText gramsInput;
    private TextView sugarPreview;
    private TextView absorbedPreview;
    private TextView typesPreview;
    private Button saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_meal);
        database = new DatabaseHelper(this);
        foodSpinner = findViewById(R.id.foodSpinner);
        mealTypeSpinner = findViewById(R.id.mealTypeSpinner);
        gramsInput = findViewById(R.id.gramsInput);
        sugarPreview = findViewById(R.id.mealSugarPreview);
        absorbedPreview = findViewById(R.id.mealAbsorbedPreview);
        typesPreview = findViewById(R.id.mealTypesPreview);
        saveButton = findViewById(R.id.saveMealButton);

        findViewById(R.id.addMealBack).setOnClickListener(v -> finish());
        setupChoices();
        gramsInput.setText("100");
        gramsInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override public void afterTextChanged(Editable editable) { updatePreview(); }
        });
        foodSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSugars = database.getSugarComponents(foods.get(position).id);
                updatePreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        saveButton.setOnClickListener(v -> saveRecord());
    }

    private void setupChoices() {
        String[] mealTypes = {"早餐", "午餐", "晚餐", "加餐"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, mealTypes);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mealTypeSpinner.setAdapter(typeAdapter);

        foods = database.getFoods(null);
        ArrayAdapter<Food> foodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, foods);
        foodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        foodSpinner.setAdapter(foodAdapter);
        if (foods.isEmpty()) {
            saveButton.setEnabled(false);
            Toast.makeText(this, "食品数据库为空，请先导入或新增食品", Toast.LENGTH_LONG).show();
        }
    }

    private void updatePreview() {
        if (foods == null || foods.isEmpty() || selectedSugars == null) return;
        Double grams = parseGrams();
        double factor = grams == null ? 0 : grams / 100.0;
        double total = 0;
        double absorbed = 0;
        StringBuilder details = new StringBuilder();
        for (SugarComponent component : selectedSugars) {
            double amount = component.contentPer100g * factor;
            double possible = amount * component.absorptionRate;
            total += amount;
            absorbed += possible;
            if (details.length() > 0) details.append("\n");
            details.append(component.sugarType)
                    .append("  ").append(format(amount)).append("g")
                    .append("  ·  预计吸收 ").append(format(possible)).append("g");
        }
        sugarPreview.setText(format(total) + " 克");
        absorbedPreview.setText("预计可能吸收：" + format(absorbed) + " 克");
        typesPreview.setText(details.length() == 0 ? "暂无糖种类数据" : details.toString());
    }

    private void saveRecord() {
        if (foods == null || foods.isEmpty()) return;
        Double grams = parseGrams();
        if (grams == null || grams <= 0 || grams > 5000) {
            gramsInput.setError("请输入 0–5000g 之间的有效重量");
            gramsInput.requestFocus();
            return;
        }
        Food food = foods.get(foodSpinner.getSelectedItemPosition());
        if (database.getSugarComponents(food.id).isEmpty()) {
            Toast.makeText(this, "该食品没有糖组成数据，无法换算", Toast.LENGTH_LONG).show();
            return;
        }
        database.insertIntake(food, (String) mealTypeSpinner.getSelectedItem(), grams);
        Toast.makeText(this, "已记录 " + food.name, Toast.LENGTH_SHORT).show();
        finish();
    }

    private Double parseGrams() {
        try {
            return Double.parseDouble(gramsInput.getText().toString().trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String format(double value) {
        return String.format(Locale.CHINA, "%.2f", value);
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
    }
}
