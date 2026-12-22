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
        if (Actions.indexOf(id) < 0) return;
        int v = count(ctx, id) + 1;
        AppState.prefs(ctx).edit().putInt(KEY_PREFIX + id, v).apply();
    }

    /** id действий, отсортированные по частоте ручного выбора. */
    public static String[] topIds(Context ctx, int n) {
        List<String> ids = new ArrayList<>();
        Collections.addAll(ids, Actions.IDS);
        Collections.sort(ids, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                int ca = count(ctx, a);
                int cb = count(ctx, b);
                if (ca != cb) return cb - ca;
                return Actions.indexOf(a) - Actions.indexOf(b);
            }
        });
        int size = Math.min(n, ids.size());
        return ids.subList(0, size).toArray(new String[size]);
    }
}
