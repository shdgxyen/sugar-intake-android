package com.hengshi.calorie;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private DatabaseHelper database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UserProfile.isCompleted(this)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        database = new DatabaseHelper(this);

        findViewById(R.id.editProfileButton).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.addMealButton).setOnClickListener(v -> openRecordPage());
        findViewById(R.id.foodDatabaseButton).setOnClickListener(v ->
                startActivity(new Intent(this, FoodDatabaseActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (database != null) refreshDashboard();
    }

    private void openRecordPage() {
        if (database.getFoodCount() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("食品数据库为空")
                    .setMessage("当前按你的要求没有预置食品。收到 Excel 数据库并导入后即可开始记录；也可以先手动新增食品测试。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("打开数据库", (dialog, which) ->
                            startActivity(new Intent(this, FoodDatabaseActivity.class)))
                    .show();
            return;
        }
        startActivity(new Intent(this, AddMealActivity.class));
    }

    private void refreshDashboard() {
        UserProfile profile = UserProfile.load(this);
        SugarSummary summary = database.getTodaySummary();
        ((TextView) findViewById(R.id.groupName)).setText(profile.group.displayName);
        ((TextView) findViewById(R.id.totalSugarText)).setText(format(summary.totalSugar));
        ((TextView) findViewById(R.id.absorbedSugarText)).setText(format(summary.estimatedAbsorbed) + " 克");
        ((TextView) findViewById(R.id.groupTip)).setText(buildTip(profile.group));
        renderSugarTypes(summary);
        renderRecords(database.getTodayIntakes());
    }

    private String buildTip(PopulationGroup group) {
        String tip;
        switch (group) {
            case DIABETES:
                tip = "糖尿病记录提示：这里展示的是食品糖组成与数据库换算值，不等于餐后血糖，也不能用于自行调整药物。";
                break;
            case FITNESS:
                tip = "健身记录提示：可以用糖种类明细比较训练前后食品，但实际利用速度还受进餐组合和个体状态影响。";
                break;
            case PREGNANT:
            case LACTATION:
                tip = "特殊阶段提示：只记录食品数据，不自动生成限糖目标；个体饮食要求请遵循医生或营养师建议。";
                break;
            case SENIOR:
                tip = "记录提示：重点看每次食用重量、糖种类和长期趋势，不把单次估算当成医学结论。";
                break;
            case GENERAL:
            default:
                tip = "记录提示：所有糖含量和吸收系数均来自本地食品数据库，应用不会自行猜测。";
                break;
        }
        if (database.getFoodCount() == 0) {
            tip += "\n\n当前数据库为空，等待导入你提供的 Excel。";
        }
        return tip;
    }

    private void renderSugarTypes(SugarSummary summary) {
        LinearLayout container = findViewById(R.id.sugarTypeContainer);
        container.removeAllViews();
        if (summary.amountByType.isEmpty()) {
            TextView empty = bodyText("今天还没有糖种类记录。\n导入食品数据库并记录食品后，这里会按糖种类汇总。 ");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(14), 0, dp(14));
            container.addView(empty);
            return;
        }
        for (Map.Entry<String, Double> entry : summary.amountByType.entrySet()) {
            String type = entry.getKey();
            double absorbed = summary.absorbedByType.containsKey(type)
                    ? summary.absorbedByType.get(type) : 0;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));
            TextView name = new TextView(this);
            name.setText(type);
            name.setTextColor(getColor(R.color.text_primary));
            name.setTextSize(15);
            TextView value = new TextView(this);
            value.setText(format(entry.getValue()) + "g  ·  预计吸收 " + format(absorbed) + "g");
            value.setTextColor(getColor(R.color.text_secondary));
            value.setTextSize(12);
            value.setGravity(Gravity.END);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(value);
            container.addView(row);
        }
    }

    private void renderRecords(List<IntakeRecord> records) {
        LinearLayout container = findViewById(R.id.recentMealsContainer);
        container.removeAllViews();
        if (records.isEmpty()) {
            TextView empty = bodyText(database.getFoodCount() == 0
                    ? "食品数据库目前为空。\n收到 Excel 后导入真实数据，再开始记录。"
                    : "今天还没有食品记录。点击“记录食品”开始。 ");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(28), dp(16), dp(28));
            empty.setBackgroundResource(R.drawable.bg_card);
            container.addView(empty, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            return;
        }

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.CHINA);
        for (IntakeRecord record : records) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(15), dp(13), dp(15), dp(13));
            card.setBackgroundResource(R.drawable.bg_card);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(record.mealType + " · " + record.foodName);
            name.setTextColor(getColor(R.color.text_primary));
            name.setTextSize(15);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            TextView detail = bodyText(String.format(Locale.CHINA,
                    "%.0fg · %s · 预计吸收 %sg",
                    record.grams, timeFormat.format(new Date(record.createdAt)),
                    format(record.estimatedAbsorbed)));
            detail.setPadding(0, dp(4), 0, 0);
            info.addView(name);
            info.addView(detail);

            TextView sugar = new TextView(this);
            sugar.setText(format(record.totalSugar) + "g\n含糖");
            sugar.setTextColor(getColor(R.color.primary));
            sugar.setTextSize(14);
            sugar.setGravity(Gravity.END);
            sugar.setTypeface(null, android.graphics.Typeface.BOLD);
            card.addView(info, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            card.addView(sugar);
            card.setOnLongClickListener(v -> {
                confirmDelete(record);
                return true;
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(8);
            container.addView(card, params);
        }
    }

    private void confirmDelete(IntakeRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("删除这条记录？")
                .setMessage(record.mealType + " · " + record.foodName + " · 含糖 " +
                        format(record.totalSugar) + "g")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    database.deleteIntake(record.id);
                    Toast.makeText(this, "记录已删除", Toast.LENGTH_SHORT).show();
                    refreshDashboard();
                })
                .show();
    }

    private TextView bodyText(String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(getColor(R.color.text_secondary));
        text.setTextSize(13);
        return text;
    }

    private static String format(double value) {
        return String.format(Locale.CHINA, "%.2f", value);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
