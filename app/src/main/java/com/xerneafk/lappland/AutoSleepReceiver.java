package com.xerneafk.lappland;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Будит автосон, даже если сервис уснул вместе с экраном. */
public class AutoSleepReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        if (AutoStatus.ACTION_SLEEP_ALARM.equals(intent.getAction())) {
            AutoStatus.onSleepAlarm(context);
        }
    }
}
