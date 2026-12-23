package com.xerneafk.lappland;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** Сетка действий 3×N со стикерами Лапланд. */
public final class ActionGrid {
    private ActionGrid() {}

    public interface OnPick {
        void onPick(String id);
    }

    public static HashMap<String, View> build(Context ctx, LinearLayout container, String selectedId, OnPick cb) {
        container.removeAllViews();
        HashMap<String, View> map = new HashMap<>();
        int cols = 3;
        float d = ctx.getResources().getDisplayMetrics().density;
        int gap = (int) (4 * d);
        int chipHeight = (int) (84 * d);
        java.util.List<Statuses.Item> items = Statuses.all(ctx);
        for (int start = 0; start < items.size(); start += cols) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            for (int c = 0; c < cols; c++) {
                int idx = start + c;
                if (idx >= items.size()) {
                    View spacer = new View(ctx);
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, chipHeight, 1f);
                    slp.setMargins(gap, gap, gap, gap);
                    row.addView(spacer, slp);
                    continue;
                }
                final Statuses.Item item = items.get(idx);
                final String id = item.id;
                LinearLayout chip = new LinearLayout(ctx);
                chip.setOrientation(LinearLayout.VERTICAL);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(ctx, 4), dp(ctx, 5), dp(ctx, 4), dp(ctx, 4));
                chip.setBackgroundResource(R.drawable.bg_chip);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, chipHeight, 1f);
                lp.setMargins(gap, gap, gap, gap);
                chip.setLayoutParams(lp);
                chip.setClickable(true);
                chip.setFocusable(true);

                ImageView img = new ImageView(ctx);
                img.setImageResource(Art.actionSticker(id));
                img.setScaleType(ImageView.ScaleType.FIT_CENTER);
                img.setContentDescription(item.label);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(ctx, 42), dp(ctx, 42));
                chip.addView(img, ilp);

                TextView label = new TextView(ctx);
                label.setText(item.label);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                label.setTextColor(ctx.getColor(item.custom ? R.color.lapp_gold : R.color.lapp_white));
                label.setGravity(Gravity.CENTER);
                label.setIncludeFontPadding(false);
                label.setSingleLine(false);
                label.setMaxLines(2);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setLineSpacing(0f, 0.92f);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = dp(ctx, 1);
                chip.addView(label, tlp);

                chip.setOnClickListener(v -> cb.onPick(id));
                row.addView(chip);
                map.put(id, chip);
            }
            container.addView(row);
        }
        mark(map, selectedId);
        return map;
    }

    public static void mark(HashMap<String, View> map, String selectedId) {
        for (Map.Entry<String, View> e : map.entrySet()) {
            e.getValue().setBackgroundResource(e.getKey().equals(selectedId)
                    ? R.drawable.bg_chip_sel : R.drawable.bg_chip);
        }
    }

    private static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
