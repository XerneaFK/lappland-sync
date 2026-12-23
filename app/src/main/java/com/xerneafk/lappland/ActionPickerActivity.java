package com.xerneafk.lappland;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import java.util.HashMap;

public class ActionPickerActivity extends Activity {
    private final HashMap<String, View> chips = new HashMap<>();
    private String gridSignature = "";
    private String initialAction = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picker);
        initialAction = AppState.getMyAction(this);
        buildGrid();
        findViewById(R.id.pickerManage).setOnClickListener(v ->
                startActivity(new Intent(this, StatusManagerActivity.class)));
        findViewById(R.id.pickerCancel).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!initialAction.equals(AppState.getMyAction(this))) {
            finish();
            return;
        }
        if (!gridSignature.equals(Statuses.signature(this))) {
            buildGrid();
        }
    }

    private void buildGrid() {
        LinearLayout grid = findViewById(R.id.pickerGrid);
        chips.clear();
        gridSignature = Statuses.signature(this);
        chips.putAll(ActionGrid.build(this, grid, AppState.getMyAction(this), this::pick));
    }

    private void pick(String id) {
        PhotoUtil.clearLocal(this);
        AppState.setMyAction(this, id);
        AutoStatus.onManualAction(this);
        ActionUsage.record(this, id);
        ActionGrid.mark(chips, id);
        LapplandWidgets.updateAll(this);
        if (AppState.isPaired(this)) {
            Ntfy.publishAsync(this);
            SyncService.ensure(this);
        }
        Intent bi = new Intent(SyncService.BROADCAST_STATE);
        bi.setPackage(getPackageName());
        sendBroadcast(bi);
        finish();
    }
}
