package com.hengshi.calorie;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FoodAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private List<Food> foods = new ArrayList<>();

    public FoodAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setFoods(List<Food> foods) {
        this.foods = foods;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return foods.size(); }
    @Override public Food getItem(int position) { return foods.get(position); }
    @Override public long getItemId(int position) { return foods.get(position).id; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_food, parent, false);
            holder = new ViewHolder();
            holder.name = convertView.findViewById(R.id.foodName);
            holder.types = convertView.findViewById(R.id.foodSugarTypes);
            holder.total = convertView.findViewById(R.id.foodTotalSugar);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        Food food = getItem(position);
        holder.name.setText(food.name);
        holder.types.setText(food.category + " · " + food.sugarTypeCount + " 种糖 · 预计可吸收 " +
                String.format(Locale.CHINA, "%.2fg/100g", food.estimatedAbsorbablePer100g));
        holder.total.setText(String.format(Locale.CHINA, "%.2fg", food.totalSugarPer100g));
        return convertView;
    }

    private static class ViewHolder {
        TextView name;
        TextView types;
        TextView total;
    }
}
