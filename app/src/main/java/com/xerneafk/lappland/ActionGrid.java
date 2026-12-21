package com.xerneafk.lappland;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** Сетка действий 3×N — используется в приложении и в диалоге выбора из виджета. */
public final class ActionGrid {
    private ActionGrid() {}

    public interface OnPick {
        void onPick(String id);
    }

    public static HashMap<String, TextView> build(Context ctx, LinearLayout container, String selectedId, OnPick cb) {
        container.removeAllViews();
        HashMap<String, TextView> map = new HashMap<>();
        int cols = 3;
        float d = ctx.getResources().getDisplayMetrics().density;
        int gap = (int) (4 * d);
        int chipHeight = (int) (72 * d);
        for (int start = 0; start < Actions.IDS.length; start += cols) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            for (int c = 0; c < cols; c++) {
                int idx = start + c;
                if (idx >= Actions.IDS.length) {
                    View spacer = new View(ctx);
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, chipHeight, 1f);
                    slp.setMargins(gap, gap, gap, gap);
                    row.addView(spacer, slp);
                    continue;
                }
                final String id = Actions.IDS[idx];
                TextView chip = new TextView(ctx);
                chip.setText(Actions.EMOJI[idx] + "\n" + Actions.LABELS[idx]);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                chip.setTextColor(ctx.getColor(R.color.lapp_white));
                chip.setGravity(Gravity.CENTER);
                chip.setIncludeFontPadding(false);
                chip.setLineSpacing(0f, 1.05f);
                chip.setPadding((int) (3 * d), (int) (6 * d), (int) (3 * d), (int) (6 * d));
                chip.setBackgroundResource(R.drawable.bg_chip);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, chipHeight, 1f);
                lp.setMargins(gap, gap, gap, gap);
                chip.setLayoutParams(lp);
                chip.setOnClickListener(v -> cb.onPick(id));
                row.addView(chip);
                map.put(id, chip);
            }
            container.addView(row);
        }
        mark(map, selectedId);
        return map;
    }

    public static void mark(HashMap<String, TextView> map, String selectedId) {
        for (Map.Entry<String, TextView> e : map.entrySet()) {
            e.getValue().setBackgroundResource(e.getKey().equals(selectedId)
                    ? R.drawable.bg_chip_sel : R.drawable.bg_chip);
        }
    }
}
