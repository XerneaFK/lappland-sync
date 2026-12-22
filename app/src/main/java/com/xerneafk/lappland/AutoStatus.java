package com.xerneafk.lappland;

import android.app.AlarmManager;
import android.app.AppOpsManager;
import android.app.PendingIntent;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;

/** Автостатус: ТикТок, Яндекс.Музыка и сон после 5 часов без экрана. */
public final class AutoStatus {
    private AutoStatus() {}

    private static final String TAG = "LapplandAuto";
    private static final String P_ENABLED = "autoEnabled";
    private static final String P_SOURCE = "autoSource";
    private static final String P_ACTION = "autoAction";
    private static final String P_SCREEN_OFF = "screenOffAt";
    private static final String P_LAST_USAGE = "lastUsageCheck";
    private static final String P_YANDEX_FG = "yandexForeground";

    public static final String ACTION_SLEEP_ALARM = "com.xerneafk.lappland.action.SLEEP_ALARM";
    public static final long SLEEP_AFTER_MS = 5L * 60L * 60L * 1000L;
    private static final long MAX_USAGE_GAP_MS = 30L * 60L * 1000L;
    private static final int SLEEP_ALARM_REQ = 4321;

    public static boolean isEnabled(Context c) {
        return AppState.prefs(c).getBoolean(P_ENABLED, true);
    }

    public static void setEnabled(Context c, boolean enabled) {
        SharedPreferences p = AppState.prefs(c);
        p.edit().putBoolean(P_ENABLED, enabled).apply();
        if (!enabled) {
            p.edit().remove(P_SOURCE).remove(P_ACTION).apply();
            cancelSleepAlarm(c);
        } else {
            p.edit().putLong(P_LAST_USAGE, System.currentTimeMillis()).apply();
            if (!isInteractive(c)) {
                long off = p.getLong(P_SCREEN_OFF, 0L);
                if (off == 0L) p.edit().putLong(P_SCREEN_OFF, System.currentTimeMillis()).apply();
                scheduleSleepAlarm(c);
            }
        }
    }

    /** Ручной выбор действия: автоматика больше не должна переписывать его при закрытии приложений. */
    public static void onManualAction(Context c) {
        AppState.prefs(c).edit().remove(P_SOURCE).remove(P_ACTION).apply();
    }

    /** Пара отвязана: снимаем будильник автосна и служебные метки. */
    public static void stop(Context c) {
        AppState.prefs(c).edit().remove(P_SOURCE).remove(P_ACTION).apply();
        cancelSleepAlarm(c);
    }

    public static boolean hasUsageAccess(Context c) {
        try {
            AppOpsManager appOps = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) return false;
            int mode;
            if (Build.VERSION.SDK_INT >= 29) {
                mode = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
            } else {
                mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
            }
            if (mode == AppOpsManager.MODE_ALLOWED) return true;
            if (mode == AppOpsManager.MODE_DEFAULT) {
                return c.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS)
                        == PackageManager.PERMISSION_GRANTED;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isInteractive(Context c) {
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isInteractive();
    }

    private static boolean isMusicActive(Context c) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        return am != null && am.isMusicActive();
    }

    /** Вызывается при старте сервиса. */
    public static void initialize(Context c) {
        SharedPreferences p = AppState.prefs(c);
        long now = System.currentTimeMillis();
        long last = p.getLong(P_LAST_USAGE, 0L);
        if (last <= 0L || now - last > MAX_USAGE_GAP_MS) {
            p.edit().putLong(P_LAST_USAGE, now).apply();
        }
        if (isInteractive(c)) {
            onScreenOn(c);
        } else {
            long off = p.getLong(P_SCREEN_OFF, 0L);
            if (off == 0L) p.edit().putLong(P_SCREEN_OFF, now).apply();
            scheduleSleepAlarm(c);
        }
    }

    public static void tick(Context c) {
        if (!isEnabled(c)) return;
        checkSleep(c);
        pollUsage(c);
    }

    public static void onScreenOff(Context c) {
        if (!isEnabled(c)) return;
        SharedPreferences p = AppState.prefs(c);
        p.edit().putLong(P_SCREEN_OFF, System.currentTimeMillis()).apply();
        scheduleSleepAlarm(c);
        String source = p.getString(P_SOURCE, "");
        String action = AppState.getMyAction(c);
        if ("tiktok".equals(source) && "tiktok".equals(action)) {
            applyAuto(c, "busy", "idle");
        } else if ("music".equals(source) && "music".equals(action) && !isMusicActive(c)) {
            applyAuto(c, "busy", "idle");
        }
    }

    public static void onScreenOn(Context c) {
        SharedPreferences p = AppState.prefs(c);
        p.edit().putLong(P_SCREEN_OFF, 0L).apply();
        cancelSleepAlarm(c);
        if (!isEnabled(c)) return;
        String source = p.getString(P_SOURCE, "");
        if ("sleep".equals(source) && "sleep".equals(AppState.getMyAction(c))) {
            applyAuto(c, "busy", "idle");
        }
    }

    public static void onSleepAlarm(Context c) {
        if (!isEnabled(c)) return;
        if (isInteractive(c)) return;
        long now = System.currentTimeMillis();
        long off = AppState.prefs(c).getLong(P_SCREEN_OFF, 0L);
        if (off > 0L && now - off >= SLEEP_AFTER_MS) {
            applyAuto(c, "sleep", "sleep");
        } else if (off > 0L) {
            scheduleSleepAlarm(c);
        }
    }

    private static void checkSleep(Context c) {
        if (!isEnabled(c) || isInteractive(c)) return;
        long off = AppState.prefs(c).getLong(P_SCREEN_OFF, 0L);
        if (off > 0L && System.currentTimeMillis() - off >= SLEEP_AFTER_MS) {
            applyAuto(c, "sleep", "sleep");
        }
    }

    public static void applyAuto(Context c, String action, String source) {
        action = Actions.normalize(action);
        SharedPreferences p = AppState.prefs(c);
        String cur = AppState.getMyAction(c);
        if (cur.equals(action)) {
            p.edit().putString(P_SOURCE, source).putString(P_ACTION, action).apply();
            return;
        }
        AppState.setMyAction(c, action);
        p.edit().putString(P_SOURCE, source).putString(P_ACTION, action).apply();
        try {
            LapplandWidgets.updateAll(c);
            if (AppState.isPaired(c)) Ntfy.publishAsync(c);
            Intent bi = new Intent(SyncService.BROADCAST_STATE);
            bi.setPackage(c.getPackageName());
            c.sendBroadcast(bi);
        } catch (Exception e) {
            Log.w(TAG, "applyAuto: " + e);
        }
    }

    private static boolean isTikTok(String pkg) {
        if (pkg == null) return false;
        return pkg.equals("com.zhiliaoapp.musically")
                || pkg.equals("com.zhiliaoapp.musically.go")
                || pkg.equals("com.ss.android.ugc.trill")
                || pkg.equals("com.ss.android.ugc.aweme");
    }

    private static boolean isYandexMusic(String pkg) {
        return "ru.yandex.music".equals(pkg);
    }

    private static void pollUsage(Context c) {
        if (!hasUsageAccess(c)) return;
        SharedPreferences p = AppState.prefs(c);
        long now = System.currentTimeMillis();
        long last = p.getLong(P_LAST_USAGE, 0L);
        if (last <= 0L || now - last > MAX_USAGE_GAP_MS) {
            p.edit().putLong(P_LAST_USAGE, now).apply();
            return;
        }
        boolean yandexFg = p.getBoolean(P_YANDEX_FG, false);
        try {
            UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) return;
            UsageEvents events = usm.queryEvents(last, now);
            if (events != null) {
                UsageEvents.Event e = new UsageEvents.Event();
                while (events.hasNextEvent()) {
                    events.getNextEvent(e);
                    int type = e.getEventType();
                    String pkg = e.getPackageName();
                    if (type == UsageEvents.Event.MOVE_TO_FOREGROUND || type == UsageEvents.Event.ACTIVITY_RESUMED) {
                        if (isTikTok(pkg)) {
                            applyAuto(c, "tiktok", "tiktok");
                            yandexFg = false;
                        } else if (isYandexMusic(pkg)) {
                            applyAuto(c, "music", "music");
                            yandexFg = true;
                        } else {
                            yandexFg = false;
                            String src = p.getString(P_SOURCE, "");
                            if ("tiktok".equals(src) && "tiktok".equals(AppState.getMyAction(c))) {
                                applyAuto(c, "busy", "idle");
                            }
                        }
                    } else if (type == UsageEvents.Event.MOVE_TO_BACKGROUND || type == UsageEvents.Event.ACTIVITY_PAUSED) {
                        if (isTikTok(pkg)) {
                            String src = p.getString(P_SOURCE, "");
                            if ("tiktok".equals(src) && "tiktok".equals(AppState.getMyAction(c))) {
                                applyAuto(c, "busy", "idle");
                            }
                        } else if (isYandexMusic(pkg)) {
                            yandexFg = false;
                            String src = p.getString(P_SOURCE, "");
                            if ("music".equals(src) && "music".equals(AppState.getMyAction(c)) && !isMusicActive(c)) {
                                applyAuto(c, "busy", "idle");
                            }
                        }
                    }
                }
            }
            p.edit().putBoolean(P_YANDEX_FG, yandexFg).putLong(P_LAST_USAGE, now).apply();
            String src = p.getString(P_SOURCE, "");
            if ("music".equals(src) && "music".equals(AppState.getMyAction(c)) && !yandexFg && !isMusicActive(c)) {
                applyAuto(c, "busy", "idle");
            }
        } catch (Exception e) {
            Log.w(TAG, "usage: " + e);
        }
    }

    private static PendingIntent sleepIntent(Context c) {
        Intent i = new Intent(c, AutoSleepReceiver.class).setAction(ACTION_SLEEP_ALARM);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, SLEEP_ALARM_REQ, i, flags);
    }

    private static void scheduleSleepAlarm(Context c) {
        if (!isEnabled(c)) return;
        long off = AppState.prefs(c).getLong(P_SCREEN_OFF, 0L);
        if (off <= 0L) return;
        long remain = SLEEP_AFTER_MS - (System.currentTimeMillis() - off);
        if (remain <= 0L) {
            if (!isInteractive(c)) applyAuto(c, "sleep", "sleep");
            return;
        }
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + remain, sleepIntent(c));
        } catch (Exception e) {
            Log.w(TAG, "alarm: " + e);
        }
    }

    private static void cancelSleepAlarm(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(sleepIntent(c));
        } catch (Exception ignored) {}
    }
}
