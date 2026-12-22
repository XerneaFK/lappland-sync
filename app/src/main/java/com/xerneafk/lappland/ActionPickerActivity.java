package com.xerneafk.lappland;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import java.util.HashMap;

public class ActionPickerActivity extends Activity {
    private final HashMap<String, View> chips = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picker);
        LinearLayout grid = findViewById(R.id.pickerGrid);
        chips.clear();
        chips.putAll(ActionGrid.build(this, grid, AppState.getMyAction(this), this::pick));
        findViewById(R.id.pickerCancel).setOnClickListener(v -> finish());
    }

    private void pick(String id) {
        AppState.setMyAction(this, id);
        AutoStatus.onManualAction(this);
        ActionUsage.record(this, id);
        ActionGrid.mark(chips, id);
        LapplandWidgets.updateAll(this);
        Ntfy.publishAsync(this);
        SyncService.ensure(this);
        Intent bi = new Intent(SyncService.BROADCAST_STATE);
        bi.setPackage(getPackageName());
        sendBroadcast(bi);
        finish();
    }
}
