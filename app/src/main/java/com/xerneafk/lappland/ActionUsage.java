package com.xerneafk.lappland;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Счётчик ручных выборов действий: из него строится ряд быстрых действий в виджете. */
public final class ActionUsage {
    private ActionUsage() {}

    private static final String KEY_PREFIX = "use_";

    public static int count(Context ctx, String id) {
        return AppState.prefs(ctx).getInt(KEY_PREFIX + id, 0);
    }

    public static void record(Context ctx, String id) {
        if (!Statuses.isKnown(ctx, id)) return;
        int v = count(ctx, id) + 1;
        AppState.prefs(ctx).edit().putInt(KEY_PREFIX + id, v).apply();
    }

    /** id статусов, отсортированные по частоте ручного выбора. */
    public static String[] topIds(Context ctx, int n) {
        List<String> ids = new ArrayList<>();
        Collections.addAll(ids, Statuses.ids(ctx));
        Collections.sort(ids, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                int ca = count(ctx, a);
                int cb = count(ctx, b);
                if (ca != cb) return cb - ca;
                return indexOf(ctx, a) - indexOf(ctx, b);
            }
        });
        int size = Math.min(n, ids.size());
        return ids.subList(0, size).toArray(new String[size]);
    }

    private static int indexOf(Context ctx, String id) {
        String[] ids = Statuses.ids(ctx);
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].equals(id)) return i;
        }
        return Integer.MAX_VALUE;
    }
}
