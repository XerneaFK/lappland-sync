package com.xerneafk.lappland;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Создание, удаление и выбор пользовательских статусов. */
public class StatusManagerActivity extends Activity {
    private EditText input;
    private LinearLayout list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_status_manager);
        input = findViewById(R.id.statusInput);
        list = findViewById(R.id.statusList);
        empty = findViewById(R.id.statusEmpty);
        findViewById(R.id.statusAddBtn).setOnClickListener(v -> addStatus());
        findViewById(R.id.statusDone).setOnClickListener(v -> finish());
        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void addStatus() {
        String label = input.getText() == null ? "" : input.getText().toString();
        try {
            CustomStatuses.Entry e = CustomStatuses.add(this, label);
            input.setText("");
            hideKeyboard();
            refreshList();
            LapplandWidgets.updateAll(this);
            Toast.makeText(this, "Статус добавлен. Нажми на него, чтобы поставить.", Toast.LENGTH_LONG).show();
        } catch (IllegalArgumentException ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        } catch (Exception ignored) {}
    }

    private void refreshList() {
        list.removeAllViews();
        List<CustomStatuses.Entry> entries = CustomStatuses.list(this);
        empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        String current = AppState.getMyAction(this);
        for (CustomStatuses.Entry e : entries) {
            boolean active = e.id.equals(current);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(8), dp(6), dp(8));
            row.setBackgroundResource(active ? R.drawable.bg_chip_sel : R.drawable.bg_chip);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(7);
            row.setLayoutParams(rowLp);
            row.setClickable(true);
            row.setOnClickListener(v -> selectStatus(e.id));

            ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.act_custom);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setContentDescription("Свой статус");
            row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            textsLp.leftMargin = dp(9);
            texts.setLayoutParams(textsLp);

            TextView label = new TextView(this);
            label.setText(e.label);
            label.setTextSize(14.5f);
            label.setTextColor(getColor(active ? R.color.lapp_gold : R.color.lapp_white));
            label.setIncludeFontPadding(false);
            label.setSingleLine(false);
            label.setMaxLines(2);
            texts.addView(label);

            TextView hint = new TextView(this);
            hint.setText("в виджете: «" + e.shortLabel + "»");
            hint.setTextSize(10.5f);
            hint.setTextColor(getColor(R.color.lapp_dim));
            hint.setIncludeFontPadding(false);
            hint.setPadding(0, dp(2), 0, 0);
            texts.addView(hint);

            row.addView(texts);

            TextView del = new TextView(this);
            del.setText("✕");
            del.setTextSize(19f);
            del.setTextColor(getColor(R.color.lapp_red_hi));
            del.setGravity(Gravity.CENTER);
            del.setContentDescription("Удалить статус");
            del.setBackgroundResource(R.drawable.bg_widget_btn);
            del.setClickable(true);
            del.setOnClickListener(v -> confirmDelete(e));
            row.addView(del, new LinearLayout.LayoutParams(dp(38), dp(38)));

            list.addView(row);
        }
    }

    private void selectStatus(String id) {
        PhotoUtil.clearLocal(this);
        AppState.setMyAction(this, id);
        AutoStatus.onManualAction(this);
        ActionUsage.record(this, id);
        LapplandWidgets.updateAll(this);
        if (AppState.isPaired(this)) {
            Ntfy.publishAsync(this);
            SyncService.ensure(this);
        }
        broadcastState();
        setResult(RESULT_OK);
        finish();
    }

    private void confirmDelete(CustomStatuses.Entry e) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить статус?")
                .setMessage("«" + e.label + "» исчезнет из списка действий и из виджета.")
                .setPositiveButton("Удалить", (dialog, which) -> deleteStatus(e.id))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void deleteStatus(String id) {
        boolean wasActive = id.equals(AppState.getMyAction(this));
        boolean removed = CustomStatuses.remove(this, id);
        if (!removed) {
            refreshList();
            return;
        }
        if (wasActive) {
            PhotoUtil.clearLocal(this);
            AppState.setMyAction(this, "busy");
            AutoStatus.onManualAction(this);
            if (AppState.isPaired(this)) Ntfy.publishAsync(this);
            SyncService.ensure(this);
            broadcastState();
        }
        LapplandWidgets.updateAll(this);
        refreshList();
        Toast.makeText(this, wasActive ? "Статус удалён. Текущий статус — «занят»." : "Статус удалён.", Toast.LENGTH_SHORT).show();
    }

    private void broadcastState() {
        Intent bi = new Intent(SyncService.BROADCAST_STATE);
        bi.setPackage(getPackageName());
        sendBroadcast(bi);
    }
}
