package com.xerneafk.lappland;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Пользовательские статусы: название, короткая метка и id для синхронизации. */
public final class CustomStatuses {
    private CustomStatuses() {}

    public static final String KEY = "customStatuses";
    public static final int MAX_COUNT = 30;
    public static final int MAX_LABEL = 30;
    public static final String DEFAULT_EMOJI = "✨";

    public static final class Entry {
        public final String id;
        public final String label;
        public final String shortLabel;
        public final String emoji;

        public Entry(String id, String label, String shortLabel, String emoji) {
            this.id = id;
            this.label = label;
            this.shortLabel = shortLabel;
            this.emoji = emoji;
        }
    }

    public static List<Entry> list(Context c) {
        List<Entry> out = new ArrayList<>();
        String raw = AppState.prefs(c).getString(KEY, "[]");
        try {
            JSONArray arr = new JSONArray(raw == null ? "[]" : raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String label = o.optString("label", "");
                String shortLabel = o.optString("short", "");
                String emoji = o.optString("emoji", DEFAULT_EMOJI);
                if (id.isEmpty() || label.isEmpty()) continue;
                if (shortLabel.isEmpty()) shortLabel = makeShort(label);
                out.add(new Entry(id, label, shortLabel, emoji.isEmpty() ? DEFAULT_EMOJI : emoji));
            }
        } catch (Exception ignored) {
            // повреждённый список лечим пустым
        }
        return out;
    }

    public static String signature(Context c) {
        return AppState.prefs(c).getString(KEY, "[]");
    }

    public static Entry find(Context c, String id) {
        if (id == null || id.isEmpty()) return null;
        for (Entry e : list(c)) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public static boolean exists(Context c, String id) {
        return find(c, id) != null;
    }

    public static Entry add(Context c, String rawLabel) {
        String label = cleanLabel(rawLabel);
        if (label.isEmpty()) throw new IllegalArgumentException("Введи название статуса");
        if (label.length() > MAX_LABEL) throw new IllegalArgumentException("Слишком длинное название: до " + MAX_LABEL + " символов");
        if (isDuplicateLabel(c, label)) throw new IllegalArgumentException("Такой статус уже есть");
        List<Entry> entries = list(c);
        if (entries.size() >= MAX_COUNT) throw new IllegalArgumentException("Можно создать не больше " + MAX_COUNT + " своих статусов");
        String id = newId(c);
        Entry e = new Entry(id, label, makeShort(label), DEFAULT_EMOJI);
        entries.add(e);
        save(c, entries);
        return e;
    }

    public static boolean remove(Context c, String id) {
        List<Entry> entries = list(c);
        boolean removed = false;
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).id.equals(id)) {
                entries.remove(i);
                removed = true;
            }
        }
        if (!removed) return false;
        save(c, entries);
        AppState.prefs(c).edit().remove("use_" + id).apply();
        return removed;
    }

    private static void save(Context c, List<Entry> entries) {
        JSONArray arr = new JSONArray();
        try {
            for (Entry e : entries) {
                JSONObject o = new JSONObject();
                o.put("id", e.id);
                o.put("label", e.label);
                o.put("short", e.shortLabel);
                o.put("emoji", e.emoji);
                arr.put(o);
            }
        } catch (Exception ignored) {}
        AppState.prefs(c).edit().putString(KEY, arr.toString()).apply();
    }

    private static String cleanLabel(String raw) {
        if (raw == null) return "";
        String s = raw.trim().replaceAll("\\s+", " ");
        return s;
    }

    private static boolean isDuplicateLabel(Context c, String label) {
        String needle = label.toLowerCase(Locale.ROOT);
        for (String built : Actions.LABELS) {
            if (built.toLowerCase(Locale.ROOT).equals(needle)) return true;
        }
        for (Entry e : list(c)) {
            if (e.label.toLowerCase(Locale.ROOT).equals(needle)) return true;
        }
        return false;
    }

    private static String makeShort(String label) {
        String s = label.trim();
        if (s.length() <= 10) return s;
        int sp = s.indexOf(' ');
        if (sp > 0 && sp <= 10) return s.substring(0, sp);
        String cut = s.substring(0, 10).trim();
        return cut + "…";
    }

    private static String newId(Context c) {
        for (int i = 0; i < 10; i++) {
            String id = "c_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
            if (find(c, id) == null) return id;
        }
        return "c_" + System.currentTimeMillis();
    }
}
