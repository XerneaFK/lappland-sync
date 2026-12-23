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
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends android.app.Activity {
    private static final String TAG = "LapplandSync";
    private static final int REQ_NOTIF = 11;
    private static final int REQ_AVATAR = 12;

    private TextView syncDot, createPairBtn, joinBtn, shareBtn, copyBtn, unpairBtn;
    private TextView addWidgetBtn, previewWidgetBtn, batteryBtn, customAvatarBtn;
    private TextView manageStatusesBtn, takePhotoBtn, openPhotoBtn, removePhotoBtn;
    private TextView pairCodeText, pairStatusText, autoStatus, usageAccessBtn;
    private LinearLayout pairNotReady, pairReady, avatarRow, actionGrid, photoButtonsRow;
    private EditText joinCodeEdit, nameEdit;
    private ImageView myAvatar, mySticker, partnerAvatar, partnerSticker, myPhotoPreview;
    private TextView myName, myAction, partnerName, partnerAction, partnerTime;
    private ImageView customSlot;
    private Switch autoSwitch;
    private final HashMap<String, View> actionChips = new HashMap<>();
    private final HashMap<String, ImageView> avatarChips = new HashMap<>();
    private boolean updatingName = false;
    private boolean updatingAuto = false;
    private String gridSignature = "";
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
        customAvatarBtn = findViewById(R.id.customAvatarBtn);
        manageStatusesBtn = findViewById(R.id.manageStatusesBtn);
        takePhotoBtn = findViewById(R.id.takePhotoBtn);
        openPhotoBtn = findViewById(R.id.openPhotoBtn);
        photoButtonsRow = findViewById(R.id.photoButtonsRow);
        removePhotoBtn = findViewById(R.id.removePhotoBtn);
        myPhotoPreview = findViewById(R.id.myPhotoPreview);
        pairCodeText = findViewById(R.id.pairCodeText);
        pairStatusText = findViewById(R.id.pairStatusText);
        autoStatus = findViewById(R.id.autoStatus);
        usageAccessBtn = findViewById(R.id.usageAccessBtn);
        autoSwitch = findViewById(R.id.autoSwitch);
        pairNotReady = findViewById(R.id.pairNotReady);
        pairReady = findViewById(R.id.pairReady);
        avatarRow = findViewById(R.id.avatarRow);
        actionGrid = findViewById(R.id.actionGrid);
        joinCodeEdit = findViewById(R.id.joinCodeEdit);
        nameEdit = findViewById(R.id.nameEdit);
        myAvatar = findViewById(R.id.myAvatar);
        mySticker = findViewById(R.id.mySticker);
        myName = findViewById(R.id.myName);
        myAction = findViewById(R.id.myAction);
        partnerAvatar = findViewById(R.id.partnerAvatar);
        partnerSticker = findViewById(R.id.partnerSticker);
        partnerName = findViewById(R.id.partnerName);
        partnerAction = findViewById(R.id.partnerAction);
        partnerTime = findViewById(R.id.partnerTime);

        buildAvatarRow();
        buildActionGrid();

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

        autoSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updatingAuto) return;
                AutoStatus.setEnabled(MainActivity.this, isChecked);
                refreshAutoUi();
                if (isChecked) SyncService.ensure(MainActivity.this);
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
        customAvatarBtn.setOnClickListener(v -> pickAvatar());
        usageAccessBtn.setOnClickListener(v -> openUsageAccessSettings());
        manageStatusesBtn.setOnClickListener(v -> startActivity(new Intent(this, StatusManagerActivity.class)));
        takePhotoBtn.setOnClickListener(v -> startActivity(new Intent(this, PhotoCaptureActivity.class)));
        openPhotoBtn.setOnClickListener(v -> openSelfPhoto());
        myPhotoPreview.setOnClickListener(v -> openSelfPhoto());
        removePhotoBtn.setOnClickListener(v -> removePhoto());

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

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_AVATAR && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (AvatarUtil.importAvatar(this, uri)) {
                AppState.setAvatar(this, "custom");
                refreshAll();
                publishNow();
                Toast.makeText(this, "Своя ава сохранена", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Не получилось загрузить фото", Toast.LENGTH_LONG).show();
            }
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
        int gap = Math.round(3 * d);
        for (int i = 0; i < Art.AVATAR_IDS.length + 1; i++) {
            final String id = i < Art.AVATAR_IDS.length ? Art.AVATAR_IDS[i] : "custom";
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setBackgroundResource(R.drawable.bg_chip);
            iv.setPadding(dp(2), dp(2), dp(2), dp(2));
            iv.setContentDescription("avatar".equals(id) ? "ава" : id);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1f);
            lp.setMargins(gap, gap, gap, gap);
            iv.setLayoutParams(lp);
            if ("custom".equals(id)) {
                customSlot = iv;
                AvatarUtil.bindCustomSlot(this, iv);
                iv.setContentDescription("Своя ава");
                iv.setOnClickListener(v -> {
                    if (AvatarUtil.hasCustom(this)) {
                        selectAvatar("custom");
                    } else {
                        pickAvatar();
                    }
                });
            } else {
                iv.setImageResource(Art.avatarRes(id));
                iv.setContentDescription("Лапланд " + (i + 1));
                iv.setOnClickListener(v -> selectAvatar(id));
            }
            avatarChips.put(id, iv);
            row.addView(iv);
        }
        avatarRow.addView(row);
    }

    private void markAvatars(String selected) {
        AvatarUtil.bindCustomSlot(this, customSlot);
        for (Map.Entry<String, ImageView> e : avatarChips.entrySet()) {
            e.getValue().setBackgroundResource(e.getKey().equals(selected)
                    ? R.drawable.bg_chip_sel : R.drawable.bg_chip);
        }
    }

    private void selectAvatar(String id) {
        if ("custom".equals(id) && !AvatarUtil.hasCustom(this)) {
            pickAvatar();
            return;
        }
        AppState.setAvatar(this, id);
        refreshAll();
        publishNow();
    }

    private void pickAvatar() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(i, REQ_AVATAR);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть выбор фото", Toast.LENGTH_LONG).show();
        }
    }

    private void buildActionGrid() {
        actionChips.clear();
        gridSignature = Statuses.signature(this);
        actionChips.putAll(ActionGrid.build(this, actionGrid, AppState.getMyAction(this), this::onActionPicked));
    }

    private void refreshAll() {
        String name = AppState.getName(this);
        updatingName = true;
        if (!nameEdit.getText().toString().equals(name)) nameEdit.setText(name);
        updatingName = false;
        myName.setText(name);
        AvatarUtil.bindApp(this, myAvatar, AppState.getAvatar(this), true);
        markAvatars(AppState.getAvatar(this));
        if (!Statuses.signature(this).equals(gridSignature)) {
            buildActionGrid();
        }
        ActionGrid.mark(actionChips, AppState.getMyAction(this));
        refreshDynamic();
    }

    private void refreshDynamic() {
        boolean paired = AppState.isPaired(this);
        String actionId = AppState.getMyAction(this);
        myAction.setText(Statuses.label(this, actionId));
        Bitmap selfPhoto = PhotoUtil.hasSelfPhoto(this) ? PhotoUtil.selfBitmap(this, 256) : null;
        if (selfPhoto != null) {
            mySticker.setImageBitmap(selfPhoto);
            mySticker.setContentDescription("Открыть своё фото");
            mySticker.setOnClickListener(v -> openSelfPhoto());
        } else {
            mySticker.setImageResource(Art.actionSticker(actionId));
            mySticker.setContentDescription("Твоё действие");
            mySticker.setOnClickListener(null);
            mySticker.setClickable(false);
        }
        ActionGrid.mark(actionChips, actionId);
        AvatarUtil.bindApp(this, myAvatar, AppState.getAvatar(this), true);
        myName.setText(AppState.getName(this));

        String pName = AppState.getPartnerName(this);
        String pAvatar = AppState.getPartnerAvatar(this);
        String pLabel = AppState.getPartnerLabel(this);
        String pAction = AppState.getPartnerAction(this);
        long pTs = AppState.getPartnerTs(this);

        partnerName.setText(pName.isEmpty() ? "Ждём…" : pName);
        if (pLabel.isEmpty()) {
            partnerAction.setText(paired ? "пока тишина" : "—");
            partnerTime.setText(paired ? "друг ещё не выбрал" : "");
            partnerSticker.setVisibility(View.VISIBLE);
            partnerSticker.setImageResource(R.drawable.ava_empty);
            partnerSticker.setContentDescription("Действие друга");
            partnerSticker.setOnClickListener(null);
            partnerSticker.setClickable(false);
        } else {
            partnerAction.setText(pLabel);
            partnerTime.setText(pTs > 0 ? LapplandWidgets.relTime(System.currentTimeMillis() - pTs) : "");
            partnerSticker.setVisibility(View.VISIBLE);
            Bitmap partnerPhoto = PhotoUtil.hasPartnerPhoto(this) ? PhotoUtil.partnerBitmap(this, 256) : null;
            if (partnerPhoto != null) {
                partnerSticker.setImageBitmap(partnerPhoto);
                partnerSticker.setContentDescription("Открыть фото друга");
                partnerSticker.setOnClickListener(v -> openPartnerPhoto());
            } else {
                partnerSticker.setImageResource(Art.actionSticker(pAction));
                partnerSticker.setContentDescription("Действие друга");
                partnerSticker.setOnClickListener(null);
                partnerSticker.setClickable(false);
            }
        }
        AvatarUtil.bindApp(this, partnerAvatar, pAvatar, false);
        refreshPhotoUi();

        pairNotReady.setVisibility(paired ? View.GONE : View.VISIBLE);
        pairReady.setVisibility(paired ? View.VISIBLE : View.GONE);
        if (paired) {
            pairCodeText.setText(AppState.formatCode(AppState.getRoom(this)));
            if (pLabel.isEmpty()) {
                pairStatusText.setText("Ждём друга… Отправь ему код пары. Как только он войдёт и выберет действие — оно появится здесь и в виджете.");
            } else {
                pairStatusText.setText("Друг: " + pName + " · " + pLabel);
            }
        }
        syncDot.setText(!paired ? "○" : (pLabel.isEmpty() ? "◌" : "●"));
        refreshAutoUi();
    }

    private void refreshPhotoUi() {
        boolean has = PhotoUtil.hasSelfPhoto(this);
        photoButtonsRow.setVisibility(has ? View.VISIBLE : View.GONE);
        myPhotoPreview.setVisibility(has ? View.VISIBLE : View.GONE);
        takePhotoBtn.setText(has ? "ЗАМЕНИТЬ ФОТО" : "ФОТО СЕЙЧАС");
        if (has) {
            Bitmap preview = PhotoUtil.selfBitmap(this, 480);
            if (preview != null) myPhotoPreview.setImageBitmap(preview);
        } else {
            myPhotoPreview.setImageDrawable(null);
        }
    }

    private void openSelfPhoto() {
        if (!PhotoUtil.hasSelfPhoto(this)) return;
        startActivity(new Intent(this, PhotoViewerActivity.class)
                .putExtra(PhotoViewerActivity.EXTRA_SELF, true));
    }

    private void openPartnerPhoto() {
        if (!PhotoUtil.hasPartnerPhoto(this)) return;
        startActivity(new Intent(this, PhotoViewerActivity.class)
                .putExtra(PhotoViewerActivity.EXTRA_SELF, false));
    }

    private void removePhoto() {
        PhotoUtil.clearLocal(this);
        refreshAll();
        publishNow();
        Toast.makeText(this, "Фото убрано из статуса", Toast.LENGTH_SHORT).show();
    }

    private void refreshAutoUi() {
        if (autoSwitch == null) return;
        boolean enabled = AutoStatus.isEnabled(this);
        updatingAuto = true;
        autoSwitch.setChecked(enabled);
        updatingAuto = false;
        boolean access = AutoStatus.hasUsageAccess(this);
        String text;
        if (!enabled) {
            text = "Автостатус выключен — действие меняется только вручную.";
        } else {
            text = "Тикток → «смотрю тикток», Яндекс Музыка → «слушаю музыку». 5 часов без экрана → «сплю».";
            if (!access) {
                text += "\nНет доступа к статистике использования — ТикТок и Музыка пока не отслеживаются; автосон работает.";
            }
        }
        autoStatus.setText(text);
        usageAccessBtn.setVisibility(enabled && !access ? View.VISIBLE : View.GONE);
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
        AutoStatus.onManualAction(this);
        ActionUsage.record(this, id);
        // Статус сменился, но фото остаётся — просто обновляем интерфейс.
        refreshDynamic();
        publishNow();
        Toast.makeText(this, "Ты: " + Statuses.label(this, id), Toast.LENGTH_SHORT).show();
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
                    AutoStatus.stop(this);
                    SyncService.stop(this);
                    LapplandWidgets.updateAll(this);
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
                    Toast.makeText(this, "Не получилось: зажми рабочий стол → Виджеты → Lappland — статусы.", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Зажми рабочий стол → Виджеты → Lappland — статусы.", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Зажми рабочий стол → Виджеты → Lappland — статусы.", Toast.LENGTH_LONG).show();
        }
    }

    private void openUsageAccessSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Exception e2) {
                Toast.makeText(this, "Настройки → Приложения → Специальный доступ → Доступ к статистике использования → Lappland Sync.", Toast.LENGTH_LONG).show();
            }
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
