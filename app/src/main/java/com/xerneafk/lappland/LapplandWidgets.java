package com.xerneafk.lappland;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

/** Сборка и обновление виджета. */
public final class LapplandWidgets {
    private LapplandWidgets() {}

    public static final String ACTION_SET_ACTION = "com.xerneafk.lappland.action.WIDGET_SET_ACTION";
    public static final String ACTION_REFRESH = "com.xerneafk.lappland.action.WIDGET_REFRESH";
    public static final String EXTRA_ACTION = "action";

    private static final int[] QUICK_VIEWS = {R.id.wQuick0, R.id.wQuick1, R.id.wQuick2, R.id.wQuick3};

    public static void updateAll(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        ComponentName cn = new ComponentName(ctx, LapplandWidgetProvider.class);
        int[] ids = m.getAppWidgetIds(cn);
        for (int id : ids) {
            try {
                m.updateAppWidget(id, build(ctx));
            } catch (Exception ignored) {}
        }
    }

    private static int piFlags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) f |= PendingIntent.FLAG_IMMUTABLE;
        return f;
    }

    private static PendingIntent actionIntent(Context ctx, String actionId) {
        Intent i = new Intent(ctx, LapplandWidgetProvider.class)
                .setAction(ACTION_SET_ACTION)
                .putExtra(EXTRA_ACTION, actionId);
        return PendingIntent.getBroadcast(ctx, 1000 + Math.max(0, Actions.indexOf(actionId)), i, piFlags());
    }

    private static PendingIntent openAppIntent(Context ctx) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, 2001, i, piFlags());
    }

    private static PendingIntent pickerIntent(Context ctx) {
        Intent i = new Intent(ctx, ActionPickerActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, 2002, i, piFlags());
    }

    private static PendingIntent refreshIntent(Context ctx) {
        Intent i = new Intent(ctx, LapplandWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(ctx, 2000, i, piFlags());
    }

    public static String relTime(long ms) {
        if (ms < 0) ms = 0;
        long sec = ms / 1000;
        if (sec < 45) return "только что";
        long min = sec / 60;
        if (min < 60) return min + " мин назад";
        long h = min / 60;
        if (h < 24) return h + " ч назад";
        long d = h / 24;
        if (d < 30) return d + " дн назад";
        long mo = d / 30;
        return mo + " мес назад";
    }

    public static RemoteViews build(Context ctx) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_lappland);
        String my = AppState.getMyAction(ctx);
        boolean paired = AppState.isPaired(ctx);
        String pName = AppState.getPartnerName(ctx);
        String pAvatar = AppState.getPartnerAvatar(ctx);
        String pEmoji = AppState.getPartnerEmoji(ctx);
        String pLabel = AppState.getPartnerLabel(ctx);
        long pTs = AppState.getPartnerTs(ctx);

        if (pName.isEmpty()) pName = paired ? "ЖДЁМ ДРУГА" : "НЕ ПОДКЛЮЧЕНО";
        if (pAvatar.isEmpty()) pAvatar = paired ? "❔" : "🔒";
        rv.setTextViewText(R.id.wPartnerAvatar, pAvatar);
        rv.setTextViewText(R.id.wPartnerName, pName.toUpperCase());
        if (pLabel.isEmpty()) {
            rv.setTextViewText(R.id.wPartnerAction, paired ? "пока тишина" : "Открой приложение");
            rv.setTextViewText(R.id.wPartnerTime, paired ? "друг ещё не выбрал действие" : "создай пару и добавь виджет");
        } else {
            rv.setTextViewText(R.id.wPartnerAction, pEmoji + " " + pLabel);
            rv.setTextViewText(R.id.wPartnerTime, "обновлено " + relTime(System.currentTimeMillis() - pTs));
        }
        rv.setTextViewText(R.id.wOwnStatus, "ТЫ · " + Actions.emoji(my) + " " + Actions.label(my));

        boolean inQuick = false;
        for (int i = 0; i < Actions.QUICK_IDS.length; i++) {
            String id = Actions.QUICK_IDS[i];
            boolean active = id.equals(my);
            if (active) inQuick = true;
            rv.setInt(QUICK_VIEWS[i], "setBackgroundResource",
                    active ? R.drawable.bg_widget_btn_active : R.drawable.bg_widget_btn);
            rv.setOnClickPendingIntent(QUICK_VIEWS[i], actionIntent(ctx, id));
        }
        rv.setInt(R.id.wQuickMore, "setBackgroundResource",
                inQuick ? R.drawable.bg_widget_btn : R.drawable.bg_widget_btn_active);
        rv.setOnClickPendingIntent(R.id.wQuickMore, pickerIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wRefresh, refreshIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wPartnerBox, openAppIntent(ctx));
        rv.setOnClickPendingIntent(R.id.widgetRoot, openAppIntent(ctx));
        return rv;
    }
}
