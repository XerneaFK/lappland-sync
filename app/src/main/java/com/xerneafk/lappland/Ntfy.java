package com.xerneafk.lappland;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Обмен статусами через публичный ntfy.sh (без регистрации). */
public final class Ntfy {
    private Ntfy() {}

    private static final String TAG = "LapplandSync";
    public static final String BASE = "https://ntfy.sh/";

    public interface Listener {
        void onPayload(JSONObject payload);
    }

    public static String topic(String room) {
        return "lappland-sync-" + room.toLowerCase();
    }

    /** Максимум текстового сообщения ntfy — 4096 байт. Оставляем запас под JSON. */
    private static final int MAX_TEXT_BYTES = 3950;
    private static final int PHOTO_CHUNK = 3000;
    private static final int PHOTO_MAX_CHUNKS = 30;

    public static String buildPayload(Context ctx) {
        try {
            String action = AppState.getMyAction(ctx);
            JSONObject o = new JSONObject();
            String avatar = AppState.getAvatar(ctx);
            o.put("v", 3);
            o.put("uid", AppState.getUid(ctx));
            o.put("name", AppState.getName(ctx));
            o.put("avatar", avatar);
            if ("custom".equals(avatar)) {
                String data = AppState.getMyAvatarData(ctx);
                if (!data.isEmpty()) o.put("avatarData", data);
            }
            o.put("action", action);
            o.put("label", Statuses.label(ctx, action));
            o.put("emoji", Statuses.emoji(ctx, action));
            if (PhotoUtil.hasSelfPhoto(ctx)) {
                String pid = AppState.getMyPhotoId(ctx);
                if (!pid.isEmpty()) o.put("pid", pid);
            }
            o.put("ts", System.currentTimeMillis());
            String out = o.toString();
            // Если вместе с кастомной авой сообщение не влезает в лимит ntfy,
            // жертвуем копией авы: у друга останется предыдущая. Фото идёт отдельными частями.
            if (out.getBytes(StandardCharsets.UTF_8).length > MAX_TEXT_BYTES && o.has("avatarData")) {
                o.remove("avatarData");
                out = o.toString();
            }
            return out;
        } catch (Exception e) {
            return "{}";
        }
    }

    public static synchronized boolean publish(Context ctx) {
        String room = AppState.getRoom(ctx);
        if (room.isEmpty()) return false;
        boolean chunksOk = true;
        if (AppState.isMyPhotoNeedsUpload(ctx)) {
            String data = AppState.getMyPhotoData(ctx);
            String pid = AppState.getMyPhotoId(ctx);
            if (data.isEmpty() || pid.isEmpty()) {
                AppState.setMyPhotoNeedsUpload(ctx, false);
            } else {
                chunksOk = publishPhotoChunks(ctx, room, pid, data);
                if (chunksOk && pid.equals(AppState.getMyPhotoId(ctx))) {
                    AppState.setMyPhotoNeedsUpload(ctx, false);
                }
                if (!chunksOk) Log.w(TAG, "photo chunks: will retry");
            }
        }
        boolean mainOk = postText(ctx, room, buildPayload(ctx));
        return mainOk && chunksOk;
    }

    private static boolean publishPhotoChunks(Context ctx, String room, String pid, String data) {
        int total = (data.length() + PHOTO_CHUNK - 1) / PHOTO_CHUNK;
        if (total <= 0 || total > PHOTO_MAX_CHUNKS) return false;
        String uid = AppState.getUid(ctx);
        for (int i = 0; i < total; i++) {
            String part = data.substring(i * PHOTO_CHUNK, Math.min(data.length(), (i + 1) * PHOTO_CHUNK));
            try {
                JSONObject o = new JSONObject();
                o.put("v", 3);
                o.put("t", "ph");
                o.put("uid", uid);
                o.put("pid", pid);
                o.put("i", i);
                o.put("n", total);
                o.put("d", part);
                if (!postText(ctx, room, o.toString())) return false;
            } catch (Exception e) {
                Log.w(TAG, "photo chunk: " + e);
                return false;
            }
        }
        return true;
    }

    private static boolean postText(Context ctx, String room, String payload) {
        HttpURLConnection c = null;
        try {
            URL url = new URL(BASE + topic(room));
            c = (HttpURLConnection) url.openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
            c.setRequestProperty("Cache-Control", "no-cache");
            byte[] data = payload.getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(data.length);
            try (OutputStream os = c.getOutputStream()) {
                os.write(data);
                os.flush();
            }
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) Log.w(TAG, "publish HTTP " + code);
            return code >= 200 && code < 300;
        } catch (Exception e) {
            Log.w(TAG, "publish failed: " + e);
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public static void publishAsync(Context ctx) {
        final Context app = ctx.getApplicationContext();
        Thread t = new Thread(() -> publish(app), "lappland-publish");
        t.setDaemon(true);
        t.start();
    }

    /** Забирает последние сообщения комнаты (история за 7 дней), без потока. */
    public static void pollHistory(Context ctx, Listener l) throws Exception {
        final String room = AppState.getRoom(ctx);
        if (room.isEmpty()) return;
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + topic(room) + "/json?poll=1&since=7d").openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                handleLine(line, l);
            }
        } finally {
            c.disconnect();
        }
    }

    /** Поток новых сообщений комнаты. Блокирующий вызов, пока соединение живо. */
    public static void stream(Context ctx, Listener l) throws Exception {
        final String room = AppState.getRoom(ctx);
        if (room.isEmpty()) return;
        // since=30s закрывает возможный разрыв между pollHistory и открытием потока
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + topic(room) + "/json?since=30s").openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(600000);
        c.setRequestProperty("Accept", "application/x-ndjson");
        try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                handleLine(line, l);
            }
        } finally {
            c.disconnect();
        }
    }

    private static void handleLine(String line, Listener l) {
        try {
            if (line == null || line.trim().isEmpty()) return;
            JSONObject ev = new JSONObject(line);
            if (!"message".equals(ev.optString("event"))) return;
            String msg = ev.optString("message", "");
            if (msg.isEmpty()) return;
            JSONObject payload = new JSONObject(msg);
            l.onPayload(payload);
        } catch (Exception ignored) {
            // чужое сообщение в теме — игнорируем
        }
    }
}
