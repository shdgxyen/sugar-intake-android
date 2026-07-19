package com.hengshi.calorie;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "hengshi.db";
    private static final int DB_VERSION = 2;

    private static final String TABLE_FOODS = "foods";
    private static final String TABLE_FOOD_SUGARS = "food_sugars";
    private static final String TABLE_INTAKES = "intake_records";
    private static final String TABLE_INTAKE_SUGARS = "intake_sugars";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        // 按需求保持空库；收到 Excel 后再导入真实食品与糖组成数据。
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // v1 是误建的卡路里数据库，字段含义完全不同，不能混入糖含量记录。
            db.execSQL("DROP TABLE IF EXISTS meal_records");
            db.execSQL("DROP TABLE IF EXISTS foods");
            createTables(db);
        }
    }

    private static void createTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_FOODS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "category TEXT NOT NULL DEFAULT '未分类'," +
                "notes TEXT NOT NULL DEFAULT ''," +
                "updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_FOOD_SUGARS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "food_id INTEGER NOT NULL," +
                "sugar_type TEXT NOT NULL," +
                "content_per_100g REAL NOT NULL CHECK(content_per_100g >= 0)," +
                "absorption_rate REAL NOT NULL CHECK(absorption_rate >= 0 AND absorption_rate <= 1)," +
                "notes TEXT NOT NULL DEFAULT ''," +
                "FOREIGN KEY(food_id) REFERENCES " + TABLE_FOODS + "(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_food_sugars_food ON " + TABLE_FOOD_SUGARS + "(food_id)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_INTAKES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "food_id INTEGER," +
                "food_name TEXT NOT NULL," +
                "meal_type TEXT NOT NULL," +
                "grams REAL NOT NULL," +
                "total_sugar REAL NOT NULL," +
                "estimated_absorbed REAL NOT NULL," +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_intake_created_at ON " + TABLE_INTAKES + "(created_at)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_INTAKE_SUGARS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "record_id INTEGER NOT NULL," +
                "sugar_type TEXT NOT NULL," +
                "sugar_amount REAL NOT NULL," +
                "estimated_absorbed REAL NOT NULL," +
                "FOREIGN KEY(record_id) REFERENCES " + TABLE_INTAKES + "(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_intake_sugars_record ON " + TABLE_INTAKE_SUGARS + "(record_id)");
    }

    public int getFoodCount() {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_FOODS, null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public List<Food> getFoods(String query) {
        List<Food> foods = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT f.id, f.name, f.category, f.notes, " +
                "COALESCE(SUM(s.content_per_100g),0) total_sugar, " +
                "COALESCE(SUM(s.content_per_100g * s.absorption_rate),0) absorbable, " +
                "COUNT(s.id) type_count FROM " + TABLE_FOODS + " f " +
                "LEFT JOIN " + TABLE_FOOD_SUGARS + " s ON s.food_id=f.id ");
        String[] args = null;
        if (query != null && !query.trim().isEmpty()) {
            sql.append("WHERE f.name LIKE ? OR f.category LIKE ? OR s.sugar_type LIKE ? ");
            String wildcard = "%" + query.trim() + "%";
            args = new String[]{wildcard, wildcard, wildcard};
        }
        sql.append("GROUP BY f.id ORDER BY f.category, f.name COLLATE LOCALIZED");
        try (Cursor cursor = getReadableDatabase().rawQuery(sql.toString(), args)) {
            while (cursor.moveToNext()) {
                Food food = new Food();
                food.id = cursor.getLong(0);
                food.name = cursor.getString(1);
                food.category = cursor.getString(2);
                food.notes = cursor.getString(3);
                food.totalSugarPer100g = cursor.getDouble(4);
                food.estimatedAbsorbablePer100g = cursor.getDouble(5);
                food.sugarTypeCount = cursor.getInt(6);
                foods.add(food);
            }
        }
        return foods;
    }

    public List<SugarComponent> getSugarComponents(long foodId) {
        List<SugarComponent> components = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_FOOD_SUGARS, null,
                "food_id=?", new String[]{String.valueOf(foodId)}, null, null,
                "sugar_type COLLATE LOCALIZED")) {
            while (cursor.moveToNext()) {
                SugarComponent component = new SugarComponent();
                component.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
                component.foodId = foodId;
                component.sugarType = cursor.getString(cursor.getColumnIndexOrThrow("sugar_type"));
                component.contentPer100g = cursor.getDouble(cursor.getColumnIndexOrThrow("content_per_100g"));
                component.absorptionRate = cursor.getDouble(cursor.getColumnIndexOrThrow("absorption_rate"));
                component.notes = cursor.getString(cursor.getColumnIndexOrThrow("notes"));
                components.add(component);
            }
        }
        return components;
    }

    public long saveFood(Food food, List<SugarComponent> sugars) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues foodValues = new ContentValues();
            foodValues.put("name", food.name.trim());
            foodValues.put("category", food.category.trim().isEmpty() ? "未分类" : food.category.trim());
            foodValues.put("notes", food.notes == null ? "" : food.notes.trim());
            foodValues.put("updated_at", System.currentTimeMillis());
            long foodId;
            if (food.id > 0) {
                db.update(TABLE_FOODS, foodValues, "id=?", new String[]{String.valueOf(food.id)});
                foodId = food.id;
                db.delete(TABLE_FOOD_SUGARS, "food_id=?", new String[]{String.valueOf(foodId)});
            } else {
                foodId = db.insertOrThrow(TABLE_FOODS, null, foodValues);
            }
            for (SugarComponent sugar : sugars) {
                ContentValues values = new ContentValues();
                values.put("food_id", foodId);
                values.put("sugar_type", sugar.sugarType.trim());
                values.put("content_per_100g", sugar.contentPer100g);
                values.put("absorption_rate", sugar.absorptionRate);
                values.put("notes", sugar.notes == null ? "" : sugar.notes.trim());
                db.insertOrThrow(TABLE_FOOD_SUGARS, null, values);
            }
            db.setTransactionSuccessful();
            return foodId;
        } finally {
            db.endTransaction();
        }
    }

    public int deleteFood(long id) {
        return getWritableDatabase().delete(TABLE_FOODS, "id=?", new String[]{String.valueOf(id)});
    }

    public long insertIntake(Food food, String mealType, double grams) {
        List<SugarComponent> components = getSugarComponents(food.id);
        double factor = grams / 100.0;
        double total = 0;
        double absorbed = 0;
        for (SugarComponent component : components) {
            total += component.contentPer100g * factor;
            absorbed += component.estimatedAbsorbablePer100g() * factor;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues record = new ContentValues();
            record.put("food_id", food.id);
            record.put("food_name", food.name);
            record.put("meal_type", mealType);
            record.put("grams", grams);
            record.put("total_sugar", total);
            record.put("estimated_absorbed", absorbed);
            record.put("created_at", System.currentTimeMillis());
            long recordId = db.insertOrThrow(TABLE_INTAKES, null, record);
            for (SugarComponent component : components) {
                double amount = component.contentPer100g * factor;
                ContentValues detail = new ContentValues();
                detail.put("record_id", recordId);
                detail.put("sugar_type", component.sugarType);
                detail.put("sugar_amount", amount);
                detail.put("estimated_absorbed", amount * component.absorptionRate);
                db.insertOrThrow(TABLE_INTAKE_SUGARS, null, detail);
            }
            db.setTransactionSuccessful();
            return recordId;
        } finally {
            db.endTransaction();
        }
    }

    public SugarSummary getTodaySummary() {
        long[] range = todayRange();
        SugarSummary summary = new SugarSummary();
        String[] args = {String.valueOf(range[0]), String.valueOf(range[1])};
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(total_sugar),0), COALESCE(SUM(estimated_absorbed),0) " +
                        "FROM " + TABLE_INTAKES + " WHERE created_at>=? AND created_at<?", args)) {
            if (cursor.moveToFirst()) {
                summary.totalSugar = cursor.getDouble(0);
                summary.estimatedAbsorbed = cursor.getDouble(1);
            }
        }
        String detailSql = "SELECT d.sugar_type, SUM(d.sugar_amount), SUM(d.estimated_absorbed) " +
                "FROM " + TABLE_INTAKE_SUGARS + " d JOIN " + TABLE_INTAKES +
                " r ON r.id=d.record_id WHERE r.created_at>=? AND r.created_at<? " +
                "GROUP BY d.sugar_type ORDER BY SUM(d.sugar_amount) DESC";
        try (Cursor cursor = getReadableDatabase().rawQuery(detailSql, args)) {
            while (cursor.moveToNext()) {
                summary.amountByType.put(cursor.getString(0), cursor.getDouble(1));
                summary.absorbedByType.put(cursor.getString(0), cursor.getDouble(2));
            }
        }
        return summary;
    }

    public List<IntakeRecord> getTodayIntakes() {
        long[] range = todayRange();
        List<IntakeRecord> records = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE_INTAKES, null,
                "created_at>=? AND created_at<?",
                new String[]{String.valueOf(range[0]), String.valueOf(range[1])},
                null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                IntakeRecord record = new IntakeRecord();
                record.id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
                record.foodId = cursor.getLong(cursor.getColumnIndexOrThrow("food_id"));
                record.foodName = cursor.getString(cursor.getColumnIndexOrThrow("food_name"));
                record.mealType = cursor.getString(cursor.getColumnIndexOrThrow("meal_type"));
                record.grams = cursor.getDouble(cursor.getColumnIndexOrThrow("grams"));
                record.totalSugar = cursor.getDouble(cursor.getColumnIndexOrThrow("total_sugar"));
                record.estimatedAbsorbed = cursor.getDouble(cursor.getColumnIndexOrThrow("estimated_absorbed"));
                record.createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"));
                records.add(record);
            }
        }
        return records;
    }

    public int deleteIntake(long id) {
        return getWritableDatabase().delete(TABLE_INTAKES, "id=?", new String[]{String.valueOf(id)});
    }

    private static long[] todayRange() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long start = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        return new long[]{start, calendar.getTimeInMillis()};
    }
}
