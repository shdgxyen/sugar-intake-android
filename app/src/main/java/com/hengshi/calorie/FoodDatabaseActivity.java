package com.hengshi.calorie;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class FoodDatabaseActivity extends Activity {
    private DatabaseHelper database;
    private FoodAdapter adapter;
    private EditText searchInput;
    private TextView countText;
    private TextView emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_database);
        database = new DatabaseHelper(this);
        adapter = new FoodAdapter(this);
        searchInput = findViewById(R.id.searchFoodInput);
        countText = findViewById(R.id.foodCountText);
        emptyText = findViewById(R.id.foodEmptyText);
        ListView listView = findViewById(R.id.foodList);
        listView.setAdapter(adapter);

        findViewById(R.id.foodDatabaseBack).setOnClickListener(v -> finish());
        findViewById(R.id.addFoodButton).setOnClickListener(v -> showFoodDialog(null));
        listView.setOnItemClickListener((parent, view, position, id) ->
                showFoodDialog(adapter.getItem(position)));
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(adapter.getItem(position));
            return true;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refreshList(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        refreshList();
    }

    private void refreshList() {
        String query = searchInput.getText().toString();
        List<Food> foods = database.getFoods(query);
        adapter.setFoods(foods);
        countText.setText("共 " + foods.size() + " 条 · 点击编辑，长按删除");
        emptyText.setVisibility(foods.isEmpty() ? View.VISIBLE : View.GONE);
        if (foods.isEmpty() && !query.trim().isEmpty()) {
            emptyText.setText("没有找到匹配的食品、分类或糖种类");
        } else if (foods.isEmpty()) {
            emptyText.setText("食品数据库目前为空\n\n收到 Excel 后会将真实食品、糖种类、含量和吸收系数导入这里。");
        }
    }

    private void showFoodDialog(Food original) {
        boolean editing = original != null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(6), dp(22), dp(12));
        EditText name = addField(form, "食品名称", "例如：某种食品", true);
        EditText category = addField(form, "分类", "例如：主食、饮料", true);
        EditText notes = addField(form, "备注（可选）", "数据来源或说明", true);

        TextView formatLabel = new TextView(this);
        formatLabel.setText("糖组成：每行填写“糖种类, 含量g/100g, 预计吸收率%”");
        formatLabel.setTextColor(getColor(R.color.text_secondary));
        formatLabel.setTextSize(12);
        formatLabel.setPadding(0, dp(12), 0, dp(4));
        form.addView(formatLabel);
        EditText sugarLines = new EditText(this);
        sugarLines.setHint("示例格式（不是预置数据）：\n糖种类A, 0, 0\n糖种类B, 0, 0");
        sugarLines.setGravity(android.view.Gravity.TOP);
        sugarLines.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        sugarLines.setTextSize(14);
        sugarLines.setBackgroundResource(R.drawable.bg_input);
        sugarLines.setPadding(dp(12), dp(10), dp(12), dp(10));
        form.addView(sugarLines, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));

        if (editing) {
            name.setText(original.name);
            category.setText(original.category);
            notes.setText(original.notes);
            sugarLines.setText(formatComponents(database.getSugarComponents(original.id)));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing ? "编辑食品糖数据" : "新增食品糖数据")
                .setView(scroll)
                .setNegativeButton("取消", null)
                .setPositiveButton(editing ? "保存" : "新增", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String foodName = name.getText().toString().trim();
                    if (foodName.isEmpty() || foodName.length() > 80) {
                        name.setError("请输入 1–80 个字符的食品名称");
                        name.requestFocus();
                        return;
                    }
                    List<SugarComponent> components;
                    try {
                        components = parseComponents(sugarLines.getText().toString());
                    } catch (IllegalArgumentException error) {
                        sugarLines.setError(error.getMessage());
                        sugarLines.requestFocus();
                        return;
                    }
                    Food food = original == null ? new Food() : original;
                    food.name = foodName;
                    food.category = category.getText().toString().trim();
                    if (food.category.isEmpty()) food.category = "未分类";
                    food.notes = notes.getText().toString().trim();
                    database.saveFood(food, components);
                    Toast.makeText(this, editing ? "食品已更新" : "食品已新增", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    refreshList();
                }));
        dialog.show();
    }

    private EditText addField(LinearLayout form, String labelText, String hint, boolean singleLine) {
        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextColor(getColor(R.color.text_secondary));
        label.setTextSize(12);
        label.setPadding(0, dp(10), 0, dp(4));
        form.addView(label);
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextSize(15);
        input.setSingleLine(singleLine);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(dp(12), 0, dp(12), 0);
        form.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        return input;
    }

    private List<SugarComponent> parseComponents(String text) {
        List<SugarComponent> components = new ArrayList<>();
        Set<String> types = new HashSet<>();
        double totalContent = 0;
        String[] lines = text.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] values = line.split("[,，]");
            if (values.length != 3) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 行需要 3 项：糖种类、含量、吸收率");
            }
            String type = values[0].trim();
            if (type.isEmpty() || type.length() > 40) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 行糖种类名称无效");
            }
            if (!types.add(type)) {
                throw new IllegalArgumentException("糖种类“" + type + "”重复，请合并成一行");
            }
            double content;
            double ratePercent;
            try {
                content = Double.parseDouble(values[1].trim());
                ratePercent = Double.parseDouble(values[2].trim().replace("%", ""));
            } catch (NumberFormatException ignored) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 行含量或吸收率不是有效数字");
            }
            if (!Double.isFinite(content) || content < 0 || content > 100) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 行含量应在 0–100g/100g 之间");
            }
            if (!Double.isFinite(ratePercent) || ratePercent < 0 || ratePercent > 100) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 行吸收率应在 0–100% 之间");
            }
            totalContent += content;
            components.add(new SugarComponent(type, content, ratePercent / 100.0));
        }
        if (components.isEmpty()) {
            throw new IllegalArgumentException("请至少填写一种糖及其数据库吸收率");
        }
        if (totalContent > 100.0001) {
            throw new IllegalArgumentException("各种糖含量合计不能超过 100g/100g");
        }
        return components;
    }

    private static String formatComponents(List<SugarComponent> components) {
        StringBuilder builder = new StringBuilder();
        for (SugarComponent component : components) {
            if (builder.length() > 0) builder.append("\n");
            builder.append(component.sugarType).append(", ")
                    .append(number(component.contentPer100g)).append(", ")
                    .append(number(component.absorptionRate * 100));
        }
        return builder.toString();
    }

    private void confirmDelete(Food food) {
        new AlertDialog.Builder(this)
                .setTitle("删除“" + food.name + "”？")
                .setMessage("食品及其糖组成会被删除；已保存的历史记录仍保留当时的数值快照。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    database.deleteFood(food.id);
                    refreshList();
                    Toast.makeText(this, "食品已删除", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.format(Locale.CHINA, "%.0f", value)
                : String.format(Locale.CHINA, "%.2f", value);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
