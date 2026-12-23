package com.xerneafk.lappland;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;

/** Сборка и обновление виджета: слева «ты», справа друг, внизу частые действия. */
public final class LapplandWidgets {
    private LapplandWidgets() {}

    public static final String ACTION_SET_ACTION = "com.xerneafk.lappland.action.WIDGET_SET_ACTION";
    public static final String ACTION_REFRESH = "com.xerneafk.lappland.action.WIDGET_REFRESH";
    public static final String EXTRA_ACTION = "action";

    private static final int[] QUICK_VIEWS = {R.id.wQuick0, R.id.wQuick1, R.id.wQuick2, R.id.wQuick3};
    private static final int[] QUICK_IMAGES = {R.id.wQuickImg0, R.id.wQuickImg1, R.id.wQuickImg2, R.id.wQuickImg3};
    private static final int[] QUICK_LABELS = {R.id.wQuickTxt0, R.id.wQuickTxt1, R.id.wQuickTxt2, R.id.wQuickTxt3};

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
                .setData(Uri.parse("lappland://action/" + Uri.encode(actionId)))
                .putExtra(EXTRA_ACTION, actionId);
        return PendingIntent.getBroadcast(ctx, 1000, i, piFlags());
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

    private static PendingIntent photoIntent(Context ctx) {
        Intent i = new Intent(ctx, PhotoCaptureActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, 2003, i, piFlags());
    }

    private static PendingIntent statusManagerIntent(Context ctx) {
        Intent i = new Intent(ctx, StatusManagerActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, 2004, i, piFlags());
    }

    private static PendingIntent photoViewerIntent(Context ctx, boolean self) {
        Intent i = new Intent(ctx, PhotoViewerActivity.class);
        i.putExtra(PhotoViewerActivity.EXTRA_SELF, self);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, self ? 2005 : 2006, i, piFlags());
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
        String pLabel = AppState.getPartnerLabel(ctx);
        String pAction = AppState.getPartnerAction(ctx);
        long pTs = AppState.getPartnerTs(ctx);

        rv.setTextViewText(R.id.wSelfName, AppState.getName(ctx).toUpperCase());
        rv.setTextViewText(R.id.wSelfAction, Statuses.label(ctx, my));
        Bitmap selfPhoto = PhotoUtil.hasSelfPhoto(ctx) ? PhotoUtil.selfBitmap(ctx, 384) : null;
        if (selfPhoto != null) {
            rv.setImageViewBitmap(R.id.wSelfSticker, selfPhoto);
        } else {
            rv.setImageViewResource(R.id.wSelfSticker, Art.actionSticker(my));
        }
        AvatarUtil.bindRemote(ctx, rv, R.id.wSelfAvatar, AppState.getAvatar(ctx), true);

        if (pName.isEmpty()) pName = paired ? "ЖДЁМ ДРУГА" : "НЕТ ПАРЫ";
        rv.setTextViewText(R.id.wPartnerName, pName.toUpperCase());
        Bitmap partnerPhoto = null;
        if (pLabel.isEmpty()) {
            if (paired) {
                rv.setTextViewText(R.id.wPartnerAction, "пока тишина");
                rv.setTextViewText(R.id.wPartnerTime, "друг ещё не выбрал");
            } else {
                rv.setTextViewText(R.id.wPartnerAction, "создай пару");
                rv.setTextViewText(R.id.wPartnerTime, "в приложении");
            }
            rv.setImageViewResource(R.id.wPartnerSticker, R.drawable.ava_empty);
        } else {
            rv.setTextViewText(R.id.wPartnerAction, pLabel);
            rv.setTextViewText(R.id.wPartnerTime, "обновлено " + relTime(System.currentTimeMillis() - pTs));
            partnerPhoto = PhotoUtil.hasPartnerPhoto(ctx) ? PhotoUtil.partnerBitmap(ctx, 384) : null;
            if (partnerPhoto != null) {
                rv.setImageViewBitmap(R.id.wPartnerSticker, partnerPhoto);
            } else {
                rv.setImageViewResource(R.id.wPartnerSticker, Art.actionSticker(pAction));
            }
        }
        AvatarUtil.bindRemote(ctx, rv, R.id.wPartnerAvatar, pAvatar, false);

        boolean inQuick = false;
        String[] quick = ActionUsage.topIds(ctx, Actions.QUICK_COUNT);
        for (int i = 0; i < QUICK_VIEWS.length && i < quick.length; i++) {
            String id = quick[i];
            boolean active = id.equals(my);
            if (active) inQuick = true;
            rv.setImageViewResource(QUICK_IMAGES[i], Art.actionSticker(id));
            rv.setTextViewText(QUICK_LABELS[i], Statuses.shortLabel(ctx, id));
            rv.setInt(QUICK_VIEWS[i], "setBackgroundResource",
                    active ? R.drawable.bg_widget_btn_active : R.drawable.bg_widget_btn);
            rv.setOnClickPendingIntent(QUICK_VIEWS[i], actionIntent(ctx, id));
        }
        rv.setInt(R.id.wQuickMore, "setBackgroundResource",
                inQuick ? R.drawable.bg_widget_btn : R.drawable.bg_widget_btn_active);
        rv.setOnClickPendingIntent(R.id.wQuickMore, pickerIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wRefresh, refreshIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wPhotoBtn, photoIntent(ctx));
        rv.setTextViewText(R.id.wPhotoTitle, selfPhoto != null ? "ЗАМЕНИТЬ ФОТО" : "СФОТОГРАФИРОВАТЬ");
        rv.setOnClickPendingIntent(R.id.wSelfSticker,
                selfPhoto != null ? photoViewerIntent(ctx, true) : openAppIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wPartnerSticker,
                partnerPhoto != null ? photoViewerIntent(ctx, false) : openAppIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wStatusBtn, statusManagerIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wSelfBox, openAppIntent(ctx));
        rv.setOnClickPendingIntent(R.id.wPartnerBox, openAppIntent(ctx));
        rv.setOnClickPendingIntent(R.id.widgetRoot, openAppIntent(ctx));
        return rv;
    }
}
