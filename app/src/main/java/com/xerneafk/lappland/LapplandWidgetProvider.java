package com.xerneafk.lappland;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class LapplandWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        LapplandWidgets.updateAll(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
                                          int appWidgetId, android.os.Bundle newOptions) {
        LapplandWidgets.updateAll(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        final String action = intent.getAction();
        if (LapplandWidgets.ACTION_SET_ACTION.equals(action)) {
            String id = intent.getStringExtra(LapplandWidgets.EXTRA_ACTION);
            if (id != null && Statuses.isKnown(context, id)) {
                PhotoUtil.clearLocal(context);
                AppState.setMyAction(context, id);
                AutoStatus.onManualAction(context);
                ActionUsage.record(context, id);
                LapplandWidgets.updateAll(context);
                Intent bi = new Intent(SyncService.BROADCAST_STATE);
                bi.setPackage(context.getPackageName());
                context.sendBroadcast(bi);
                if (AppState.isPaired(context)) {
                    final Context app = context.getApplicationContext();
                    final BroadcastReceiver.PendingResult pr = goAsync();
                    Thread t = new Thread(() -> {
                        try { Ntfy.publish(app); } catch (Exception ignored) {}
                        finally { pr.finish(); }
                    }, "lappland-widget-publish");
                    t.setDaemon(true);
                    t.start();
                    SyncService.ensure(context);
                }
            }
            return;
        }
        if (LapplandWidgets.ACTION_REFRESH.equals(action)) {
            LapplandWidgets.updateAll(context);
            if (AppState.isPaired(context)) {
                final Context app = context.getApplicationContext();
                final BroadcastReceiver.PendingResult pr = goAsync();
                Thread t = new Thread(() -> {
                    try { Ntfy.publish(app); } catch (Exception ignored) {}
                    finally { pr.finish(); }
                }, "lappland-widget-refresh");
                t.setDaemon(true);
                t.start();
                SyncService.ensure(context);
            }
            return;
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onEnabled(Context context) {
        LapplandWidgets.updateAll(context);
    }
}
