package com.xerneafk.lappland;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        LapplandWidgets.updateAll(context);
        if (AppState.isPaired(context)) {
            SyncService.ensure(context);
        }
    }
}
