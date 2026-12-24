package com.xerneafk.lappland;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.security.SecureRandom;
import java.util.UUID;

public final class AppState {
    private AppState() {}

    private static final String PREFS = "lappland_sync";
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getUid(Context c) {
        SharedPreferences p = prefs(c);
        String v = p.getString("uid", null);
        if (v == null || v.length() < 4) {
            v = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            p.edit().putString("uid", v).apply();
        }
        return v;
    }

    public static String getName(Context c) {
        String v = prefs(c).getString("name", "");
        return v == null || v.trim().isEmpty() ? "Lappland" : v;
    }

    public static void setName(Context c, String v) {
        prefs(c).edit().putString("name", v == null ? "" : v.trim()).apply();
    }

    public static String getAvatar(Context c) {
        String v = prefs(c).getString("avatar", "lap1");
        return Art.normalizeAvatar(v);
    }

    public static void setAvatar(Context c, String v) {
        prefs(c).edit().putString("avatar", Art.normalizeAvatar(v)).apply();
    }

    /** Маленькая base64-копия своей авы для передачи другу. */
    public static String getMyAvatarData(Context c) {
        return prefs(c).getString("myAvatarData", "");
    }

    public static void setMyAvatarData(Context c, String base64) {
        prefs(c).edit().putString("myAvatarData", base64 == null ? "" : base64).apply();
    }

    public static String getMyAction(Context c) {
        String v = prefs(c).getString("myAction", Actions.DEFAULT_ACTION);
        return Statuses.isKnown(c, v) ? v : Actions.DEFAULT_ACTION;
    }

    public static void setMyAction(Context c, String id) {
        // Фото намеренно не сбрасываем: его можно заменить или убрать только вручную.
        prefs(c).edit().putString("myAction", Statuses.normalize(c, id)).apply();
    }

    public static String getMyPhotoData(Context c) {
        return prefs(c).getString("myPhotoData", "");
    }

    public static void setMyPhotoData(Context c, String base64) {
        prefs(c).edit().putString("myPhotoData", base64 == null ? "" : base64).apply();
    }

    public static String getMyPhotoId(Context c) {
        return prefs(c).getString("myPhotoId", "");
    }

    public static void setMyPhotoId(Context c, String id) {
        prefs(c).edit().putString("myPhotoId", id == null ? "" : id).apply();
    }

    public static boolean isMyPhotoNeedsUpload(Context c) {
        return prefs(c).getBoolean("myPhotoNeedsUpload", false);
    }

    public static void setMyPhotoNeedsUpload(Context c, boolean v) {
        prefs(c).edit().putBoolean("myPhotoNeedsUpload", v).apply();
    }

    public static String getRoom(Context c) {
        return prefs(c).getString("room", "");
    }

    /** Устанавливает комнату и сбрасывает данные друга. */
    public static void setRoom(Context c, String room) {
        SharedPreferences.Editor ed = prefs(c).edit()
                .putString("room", room)
                .remove("partnerName").remove("partnerAvatar").remove("partnerAction")
                .remove("partnerLabel").remove("partnerEmoji").remove("partnerTs")
                .remove("partnerSeen").remove("partnerAvatarData")
                .remove("partnerPhotoId").remove("partnerPhotoData")
                .remove("partnerPhotoPendingId").remove("partnerPhotoPendingData")
                .remove("lastEventId");
        if (!getMyPhotoData(c).isEmpty()) ed.putBoolean("myPhotoNeedsUpload", true);
        ed.apply();
    }

    public static String getPartnerName(Context c) { return prefs(c).getString("partnerName", ""); }
    public static String getPartnerAvatar(Context c) {
        String v = prefs(c).getString("partnerAvatar", "");
        if (v.isEmpty()) return "empty";
        if ("empty".equals(v)) return "empty";
        return Art.normalizeAvatar(v);
    }
    public static String getPartnerAvatarData(Context c) { return prefs(c).getString("partnerAvatarData", ""); }
    public static String getPartnerEmoji(Context c) { return prefs(c).getString("partnerEmoji", ""); }
    public static String getPartnerLabel(Context c) { return prefs(c).getString("partnerLabel", ""); }
    public static String getPartnerAction(Context c) { return prefs(c).getString("partnerAction", ""); }
    public static long getPartnerTs(Context c) { return prefs(c).getLong("partnerTs", 0L); }
    public static long getPartnerSeen(Context c) { return prefs(c).getLong("partnerSeen", 0L); }
    public static String getPartnerPhotoId(Context c) { return prefs(c).getString("partnerPhotoId", ""); }
    public static String getPartnerPhotoData(Context c) { return prefs(c).getString("partnerPhotoData", ""); }

    /** ID последнего сообщения ntfy, которое уже обработано этим телефоном. */
    public static String getLastEventId(Context c) {
        return prefs(c).getString("lastEventId", "");
    }

    public static void setLastEventId(Context c, String id) {
        prefs(c).edit().putString("lastEventId", id == null ? "" : id).apply();
    }

    /**
     * Складывает принятые по частям фото друга. Если статус с этим pid уже пришёл,
     * сразу возвращает true — сервис обновит виджет и приложение.
     */
    public static boolean setPartnerPhotoPending(Context c, String pid, String data) {
        SharedPreferences p = prefs(c);
        String curId = p.getString("partnerPhotoId", "");
        boolean applyNow = pid.equals(curId);
        SharedPreferences.Editor ed = p.edit()
                .putString("partnerPhotoPendingId", pid)
                .putString("partnerPhotoPendingData", data);
        if (applyNow) ed.putString("partnerPhotoData", data);
        ed.apply();
        return applyNow;
    }

    /** Применяет сообщение друга. Возвращает true, если что-то обновилось. */
    public static boolean applyPartner(Context c, JSONObject p) {
        if (p == null) return false;
        String uid = p.optString("uid", "");
        if (uid.isEmpty() || uid.equals(getUid(c))) return false;
        long ts = p.optLong("ts", 0L);
        if (ts == 0L) ts = System.currentTimeMillis();
        // Порядок задаёт курсор ntfy (ID сообщения), а не часы отправителя:
        // при сбитых часах телефона статус всё равно должен примениться.
        String action = p.optString("action", "");
        String label = p.optString("label", "");
        String emoji = p.optString("emoji", "");
        if (Actions.indexOf(action) >= 0) {
            label = Actions.label(action);
            emoji = Actions.emoji(action);
        }
        if (label.isEmpty()) return false;
        if (emoji.isEmpty()) emoji = "❔";
        String name = p.optString("name", "").trim();
        if (name.isEmpty()) name = getPartnerName(c);
        if (name.isEmpty()) name = "Друг";
        if (name.length() > 24) name = name.substring(0, 24);
        String rawAvatar = p.optString("avatar", "");
        String avatar = Art.normalizeAvatar(rawAvatar);
        String avatarData = p.optString("avatarData", "");
        if ("custom".equals(avatar)) {
            if (avatarData.isEmpty()) {
                avatarData = getPartnerAvatarData(c);
                if (avatarData.isEmpty()) avatar = "lap1";
            }
        } else {
            avatarData = "";
        }
        String pid = p.optString("pid", "");
        String pendingId = prefs(c).getString("partnerPhotoPendingId", "");
        String pendingData = prefs(c).getString("partnerPhotoPendingData", "");
        String photoData = "";
        if (!pid.isEmpty()) {
            String curId = getPartnerPhotoId(c);
            String curData = getPartnerPhotoData(c);
            if (pid.equals(curId) && !curData.isEmpty()) {
                photoData = curData;
            } else if (pid.equals(pendingId)) {
                photoData = pendingData;
            }
        }
        prefs(c).edit()
                .putString("partnerName", name)
                .putString("partnerAvatar", avatar)
                .putString("partnerAvatarData", avatarData)
                .putString("partnerAction", action)
                .putString("partnerLabel", label)
                .putString("partnerEmoji", emoji)
                .putLong("partnerTs", ts)
                .putLong("partnerSeen", System.currentTimeMillis())
                .putString("partnerPhotoId", pid)
                .putString("partnerPhotoData", photoData)
                .apply();
        return true;
    }

    public static void clearPair(Context c) {
        prefs(c).edit()
                .remove("room")
                .remove("partnerName").remove("partnerAvatar").remove("partnerAction")
                .remove("partnerLabel").remove("partnerEmoji").remove("partnerTs")
                .remove("partnerSeen").remove("partnerAvatarData")
                .remove("partnerPhotoId").remove("partnerPhotoData")
                .remove("partnerPhotoPendingId").remove("partnerPhotoPendingData")
                .remove("lastEventId")
                .apply();
    }

    public static boolean isPaired(Context c) {
        return !getRoom(c).isEmpty();
    }

    /** Оставляет только A-Z0-9, в верхнем регистре. */
    public static String normalizeCode(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        String up = s.toUpperCase();
        for (int i = 0; i < up.length(); i++) {
            char ch = up.charAt(i);
            if ((ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')) sb.append(ch);
        }
        String out = sb.toString();
        return out.length() > 8 ? out.substring(0, 8) : out;
    }

    public static String formatCode(String code) {
        String n = normalizeCode(code);
        if (n.length() == 8) return n.substring(0, 4) + "-" + n.substring(4);
        return n;
    }

    public static String generateCode() {
        SecureRandom rnd = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append(CODE_CHARS.charAt(rnd.nextInt(CODE_CHARS.length())));
        return sb.toString();
    }
}
