package com.xerneafk.lappland;

import android.Manifest;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends android.app.Activity {
    private static final String TAG = "LapplandSync";
    private static final int REQ_NOTIF = 11;

    private TextView syncDot, createPairBtn, joinBtn, shareBtn, copyBtn, unpairBtn;
    private TextView addWidgetBtn, previewWidgetBtn, batteryBtn;
    private TextView pairCodeText, pairStatusText;
    private LinearLayout pairNotReady, pairReady, avatarRow, actionGrid;
    private EditText joinCodeEdit, nameEdit;
    private TextView myAvatar, myName, myAction, partnerAvatar, partnerName, partnerAction, partnerTime;
    private final HashMap<String, TextView> actionChips = new HashMap<>();
    private final HashMap<String, TextView> avatarChips = new HashMap<>();
    private boolean updatingName = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable publishTask = () -> {
        LapplandWidgets.updateAll(this);
        Ntfy.publishAsync(this);
        SyncService.ensure(this);
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refreshDynamic();
            handler.postDelayed(this, 30000);
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshDynamic();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        syncDot = findViewById(R.id.syncDot);
        createPairBtn = findViewById(R.id.createPairBtn);
        joinBtn = findViewById(R.id.joinBtn);
        shareBtn = findViewById(R.id.shareBtn);
        copyBtn = findViewById(R.id.copyBtn);
        unpairBtn = findViewById(R.id.unpairBtn);
        addWidgetBtn = findViewById(R.id.addWidgetBtn);
        previewWidgetBtn = findViewById(R.id.previewWidgetBtn);
        batteryBtn = findViewById(R.id.batteryBtn);
        pairCodeText = findViewById(R.id.pairCodeText);
        pairStatusText = findViewById(R.id.pairStatusText);
        pairNotReady = findViewById(R.id.pairNotReady);
        pairReady = findViewById(R.id.pairReady);
        avatarRow = findViewById(R.id.avatarRow);
        actionGrid = findViewById(R.id.actionGrid);
        joinCodeEdit = findViewById(R.id.joinCodeEdit);
        nameEdit = findViewById(R.id.nameEdit);
        myAvatar = findViewById(R.id.myAvatar);
        myName = findViewById(R.id.myName);
        myAction = findViewById(R.id.myAction);
        partnerAvatar = findViewById(R.id.partnerAvatar);
        partnerName = findViewById(R.id.partnerName);
        partnerAction = findViewById(R.id.partnerAction);
        partnerTime = findViewById(R.id.partnerTime);

        buildAvatarRow();
        actionChips.clear();
        actionChips.putAll(ActionGrid.build(this, actionGrid, AppState.getMyAction(this), this::onActionPicked));

        nameEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (updatingName) return;
                AppState.setName(MainActivity.this, s.toString());
                myName.setText(AppState.getName(MainActivity.this));
                schedulePublish(1200);
            }
        });

        createPairBtn.setOnClickListener(v -> createPair());
        joinBtn.setOnClickListener(v -> joinPair());
        shareBtn.setOnClickListener(v -> shareCode());
        copyBtn.setOnClickListener(v -> copyCode());
        unpairBtn.setOnClickListener(v -> confirmUnpair());
        addWidgetBtn.setOnClickListener(v -> addWidget());
        previewWidgetBtn.setOnClickListener(v -> startActivity(new Intent(this, WidgetPreviewActivity.class)));
        batteryBtn.setOnClickListener(v -> openBatterySettings());

        refreshAll();
        if (AppState.isPaired(this)) SyncService.ensure(this);
        askNotificationPermission();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter(SyncService.BROADCAST_STATE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, f);
        }
        handler.post(ticker);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(ticker);
        try { unregisterReceiver(stateReceiver); } catch (Exception ignored) {}
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAll();
        if (AppState.isPaired(this)) SyncService.ensure(this);
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void buildAvatarRow() {
        avatarRow.removeAllViews();
        avatarChips.clear();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        float d = getResources().getDisplayMetrics().density;
        for (String a : Actions.AVATARS) {
            final String av = a;
            TextView tv = new TextView(this);
            tv.setText(av);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
            tv.setGravity(Gravity.CENTER);
            tv.setIncludeFontPadding(false);
            tv.setBackgroundResource(R.drawable.bg_chip);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
            int g = dp(4);
            lp.setMargins(g, g, g, g);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> {
                AppState.setAvatar(this, av);
                markAvatars(av);
                myAvatar.setText(av);
                publishNow();
            });
            row.addView(tv);
            avatarChips.put(av, tv);
        }
        avatarRow.addView(row);
    }

    private void markAvatars(String selected) {
        for (Map.Entry<String, TextView> e : avatarChips.entrySet()) {
            e.getValue().setBackgroundResource(e.getKey().equals(selected) ? R.drawable.bg_chip_sel : R.drawable.bg_chip);
        }
    }

    private void refreshAll() {
        String name = AppState.getName(this);
        updatingName = true;
        if (!nameEdit.getText().toString().equals(name)) nameEdit.setText(name);
        updatingName = false;
        myName.setText(name);
        myAvatar.setText(AppState.getAvatar(this));
        markAvatars(AppState.getAvatar(this));
        ActionGrid.mark(actionChips, AppState.getMyAction(this));
        refreshDynamic();
    }

    private void refreshDynamic() {
        boolean paired = AppState.isPaired(this);
        String actionId = AppState.getMyAction(this);
        myAction.setText(Actions.emoji(actionId) + " " + Actions.label(actionId));
        ActionGrid.mark(actionChips, actionId);
        myAvatar.setText(AppState.getAvatar(this));
        myName.setText(AppState.getName(this));

        String pName = AppState.getPartnerName(this);
        String pAvatar = AppState.getPartnerAvatar(this);
        String pLabel = AppState.getPartnerLabel(this);
        String pEmoji = AppState.getPartnerEmoji(this);
        long pTs = AppState.getPartnerTs(this);
        partnerAvatar.setText(pAvatar.isEmpty() ? "❔" : pAvatar);
        partnerName.setText(pName.isEmpty() ? "Ждём…" : pName);
        partnerAction.setText(pLabel.isEmpty() ? "—" : pEmoji + " " + pLabel);
        partnerTime.setText(pTs > 0 ? "обновлено " + LapplandWidgets.relTime(System.currentTimeMillis() - pTs) : "");

        pairNotReady.setVisibility(paired ? View.GONE : View.VISIBLE);
        pairReady.setVisibility(paired ? View.VISIBLE : View.GONE);
        if (paired) {
            pairCodeText.setText(AppState.formatCode(AppState.getRoom(this)));
            if (pLabel.isEmpty()) {
                pairStatusText.setText("Ждём друга… Отправь ему код пары. Как только он войдёт и выберет действие — оно появится здесь и в виджете.");
            } else {
                pairStatusText.setText("Друг: " + pName + " · " + pEmoji + " " + pLabel);
            }
        }
        syncDot.setText(!paired ? "○" : (pLabel.isEmpty() ? "◌" : "●"));
    }

    private void schedulePublish(long delayMs) {
        handler.removeCallbacks(publishTask);
        handler.postDelayed(publishTask, delayMs);
    }

    private void publishNow() {
        handler.removeCallbacks(publishTask);
        publishTask.run();
    }

    private void onActionPicked(String id) {
        AppState.setMyAction(this, id);
        ActionGrid.mark(actionChips, id);
        myAction.setText(Actions.emoji(id) + " " + Actions.label(id));
        publishNow();
        Toast.makeText(this, "Ты: " + Actions.label(id), Toast.LENGTH_SHORT).show();
    }

    private void createPair() {
        String code = AppState.generateCode();
        AppState.setRoom(this, code);
        refreshAll();
        publishNow();
        Toast.makeText(this, "Пара создана. Отправь код другу.", Toast.LENGTH_LONG).show();
        shareCode();
    }

    private void joinPair() {
        String raw = joinCodeEdit.getText().toString();
        String code = AppState.normalizeCode(raw);
        if (code.length() != 8) {
            Toast.makeText(this, "Код должен состоять из 8 символов: XXXX-XXXX", Toast.LENGTH_LONG).show();
            return;
        }
        AppState.setRoom(this, code);
        joinCodeEdit.setText("");
        refreshAll();
        publishNow();
        Toast.makeText(this, "Подключаемся к паре… Ждём данные друга.", Toast.LENGTH_LONG).show();
    }

    private void shareCode() {
        String code = AppState.formatCode(AppState.getRoom(this));
        if (code.isEmpty()) return;
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, "Подключайся к Lappland Sync! Код пары: " + code
                + "\nСкачай приложение Lappland Sync, введи этот код — и мы будем видеть статусы друг друга в виджетах.");
        try {
            startActivity(Intent.createChooser(i, "Отправить код пары"));
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть меню «Поделиться»", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyCode() {
        String code = AppState.formatCode(AppState.getRoom(this));
        if (code.isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Lappland Sync", code));
            Toast.makeText(this, "Код скопирован: " + code, Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmUnpair() {
        new AlertDialog.Builder(this)
                .setTitle("Отвязать пару?")
                .setMessage("Код пары перестанет работать, а виджет перестанет получать статус друга.")
                .setPositiveButton("Отвязать", (dialog, which) -> {
                    AppState.clearPair(this);
                    SyncService.stop(this);
                    LapplandWidgets.updateAll(this);
                    if (pairReady.getVisibility() == View.VISIBLE) {
                        pairNotReady.setVisibility(View.VISIBLE);
                        pairReady.setVisibility(View.GONE);
                    }
                    refreshAll();
                    Toast.makeText(this, "Пара отвязана.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void addWidget() {
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                AppWidgetManager m = AppWidgetManager.getInstance(this);
                boolean ok = m.requestPinAppWidget(new ComponentName(this, LapplandWidgetProvider.class), null, null);
                if (ok) {
                    Toast.makeText(this, "Подтверди добавление виджета на экране.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Не получилось: зажми рабочий стол → Виджеты → Lappland — статус друга.", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Зажми рабочий стол → Виджеты → Lappland — статус друга.", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Зажми рабочий стол → Виджеты → Lappland — статус друга.", Toast.LENGTH_LONG).show();
        }
    }

    private void openBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e2) {
                Toast.makeText(this, "Открой Настройки → Приложения → Lappland Sync → Батарея → Без ограничений.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
