package com.xerneafk.lappland;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

/** Фоновый приём статусов друга через поток ntfy.sh. */
public class SyncService extends Service {
    private static final String TAG = "LapplandSync";
    public static final String ACTION_START = "com.xerneafk.lappland.action.SERVICE_START";
    public static final String BROADCAST_STATE = "com.xerneafk.lappland.STATE_CHANGED";
    public static final String CHANNEL_ID = "lappland_sync";
    private static final int NOTIF_ID = 4101;

    private volatile boolean running = false;
    private Thread subThread;
    private Handler autoHandler;
    private boolean screenReceiverRegistered = false;

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String a = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                AutoStatus.onScreenOff(context);
            } else if (Intent.ACTION_SCREEN_ON.equals(a) || Intent.ACTION_USER_PRESENT.equals(a)) {
                AutoStatus.onScreenOn(context);
            }
        }
    };

    private final Runnable autoTicker = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            try {
                AutoStatus.tick(SyncService.this);
            } catch (Exception e) {
                Log.w(TAG, "auto tick: " + e);
            }
            if (autoHandler != null) autoHandler.postDelayed(this, 5000L);
        }
    };

    public static void ensure(Context ctx) {
        if (AppState.getRoom(ctx).isEmpty()) return;
        Intent i = new Intent(ctx, SyncService.class).setAction(ACTION_START);
        try {
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception e) {
            Log.w(TAG, "ensure: " + e);
        }
    }

    public static void stop(Context ctx) {
        try {
            ctx.stopService(new Intent(ctx, SyncService.class));
        } catch (Exception ignored) {}
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        createChannel();
        autoHandler = new Handler(Looper.getMainLooper());
        IntentFilter sf = new IntentFilter();
        sf.addAction(Intent.ACTION_SCREEN_OFF);
        sf.addAction(Intent.ACTION_SCREEN_ON);
        sf.addAction(Intent.ACTION_USER_PRESENT);
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenReceiver, sf, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(screenReceiver, sf);
            }
            screenReceiverRegistered = true;
        } catch (Exception e) {
            Log.w(TAG, "screen receiver: " + e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            startForeground(NOTIF_ID, buildNotification());
        } catch (Exception e) {
            Log.w(TAG, "startForeground: " + e);
        }
        if (AppState.getRoom(this).isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        AutoStatus.initialize(this);
        if (autoHandler != null) {
            autoHandler.removeCallbacks(autoTicker);
            autoHandler.postDelayed(autoTicker, 3000L);
        }
        if (subThread == null || !subThread.isAlive()) {
            subThread = new Thread(this::loop, "lappland-subscriber");
            subThread.setDaemon(true);
            subThread.start();
        }
        return START_STICKY;
    }

    private void loop() {
        int backoff = 1000;
        while (running) {
            if (AppState.getRoom(this).isEmpty()) {
                sleep(2000);
                continue;
            }
            try {
                Ntfy.pollHistory(this, this::handlePayload);
            } catch (Exception e) {
                Log.w(TAG, "history: " + e);
            }
            try {
                Ntfy.stream(this, this::handlePayload);
                backoff = 1000;
            } catch (Exception e) {
                Log.w(TAG, "stream: " + e);
            }
            if (!running) break;
            sleep(backoff);
            backoff = Math.min(15000, backoff * 2);
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }

    private void handlePayload(JSONObject p) {
        try {
            if (!AppState.applyPartner(this, p)) return;
            LapplandWidgets.updateAll(this);
            updateNotification();
            Intent bi = new Intent(BROADCAST_STATE);
            bi.setPackage(getPackageName());
            sendBroadcast(bi);
        } catch (Exception e) {
            Log.w(TAG, "handle: " + e);
        }
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification());
        } catch (Exception ignored) {}
    }

    private Notification buildNotification() {
        String label = AppState.getPartnerLabel(this);
        String text = label.isEmpty()
                ? getString(R.string.notif_wait)
                : "Друг: " + AppState.getPartnerEmoji(this) + " " + label;
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, piFlags);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CHANNEL_ID);
        } else {
            b = new Notification.Builder(this);
        }
        b.setSmallIcon(R.drawable.ic_stat_wolf)
                .setContentTitle(getString(R.string.notif_title))
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setPriority(Notification.PRIORITY_LOW);
        if (Build.VERSION.SDK_INT >= 31) {
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return b.build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                        getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
                ch.setDescription(getString(R.string.channel_desc));
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        if (autoHandler != null) autoHandler.removeCallbacksAndMessages(null);
        if (screenReceiverRegistered) {
            try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
            screenReceiverRegistered = false;
        }
        if (subThread != null) subThread.interrupt();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
