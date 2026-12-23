package com.xerneafk.lappland;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Единый каталог статусов: встроенные действия + пользовательские статусы. */
public final class Statuses {
    private Statuses() {}

    public static final class Item {
        public final String id;
        public final String label;
        public final String shortLabel;
        public final String emoji;
        public final boolean custom;

        public Item(String id, String label, String shortLabel, String emoji, boolean custom) {
            this.id = id;
            this.label = label;
            this.shortLabel = shortLabel;
            this.emoji = emoji;
            this.custom = custom;
        }
    }

    public static List<Item> all(Context c) {
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < Actions.IDS.length; i++) {
            out.add(new Item(Actions.IDS[i], Actions.LABELS[i], Actions.SHORT[i], Actions.EMOJI[i], false));
        }
        for (CustomStatuses.Entry e : CustomStatuses.list(c)) {
            out.add(new Item(e.id, e.label, e.shortLabel, e.emoji, true));
        }
        return out;
    }

    public static String[] ids(Context c) {
        List<Item> list = all(c);
        String[] out = new String[list.size()];
        for (int i = 0; i < list.size(); i++) out[i] = list.get(i).id;
        return out;
    }

    public static Item find(Context c, String id) {
        if (id == null || id.isEmpty()) return null;
        int bi = Actions.indexOf(id);
        if (bi >= 0) {
            return new Item(id, Actions.LABELS[bi], Actions.SHORT[bi], Actions.EMOJI[bi], false);
        }
        CustomStatuses.Entry e = CustomStatuses.find(c, id);
        if (e != null) return new Item(e.id, e.label, e.shortLabel, e.emoji, true);
        return null;
    }

    public static boolean isKnown(Context c, String id) {
        return Actions.indexOf(id) >= 0 || CustomStatuses.exists(c, id);
    }

    public static String normalize(Context c, String id) {
        return isKnown(c, id) ? id : Actions.DEFAULT_ACTION;
    }

    public static String label(Context c, String id) {
        Item it = find(c, id);
        return it != null ? it.label : Actions.label(Actions.DEFAULT_ACTION);
    }

    public static String shortLabel(Context c, String id) {
        Item it = find(c, id);
        return it != null ? it.shortLabel : Actions.shortLabel(Actions.DEFAULT_ACTION);
    }

    public static String emoji(Context c, String id) {
        Item it = find(c, id);
        return it != null ? it.emoji : Actions.emoji(Actions.DEFAULT_ACTION);
    }

    public static String signature(Context c) {
        return CustomStatuses.signature(c);
    }
}
