package com.xerneafk.lappland;

public final class Actions {
    private Actions() {}

    public static final String[] IDS = {
            "tiktok", "poop", "smoke", "sleep", "eat", "game",
            "study", "music", "walk", "shower", "chill", "busy"
    };
    public static final String[] EMOJI = {
            "📱", "🚽", "🚬", "😴", "🍜", "🎮",
            "📚", "🎧", "🚶", "🚿", "🛋️", "⚔️"
    };
    public static final String[] LABELS = {
            "смотрю тикток", "сру", "курю", "сплю", "ем", "играю",
            "учусь", "слушаю музыку", "гуляю", "в душе", "чиллю", "занят"
    };
    public static final String[] SHORT = {
            "тикток", "сру", "курю", "сплю", "ем", "играю",
            "учусь", "музыка", "гуляю", "душ", "чиллю", "занят"
    };
    public static final String[] AVATARS = {"🐺", "🦊", "🐈", "🐰", "👾", "🖤"};
    public static final String DEFAULT_ACTION = "sleep";
    public static final String[] QUICK_IDS = {"tiktok", "poop", "smoke", "sleep"};

    public static int indexOf(String id) {
        if (id == null) return -1;
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return i;
        }
        return -1;
    }

    public static String normalize(String id) {
        return indexOf(id) >= 0 ? id : DEFAULT_ACTION;
    }

    public static String emoji(String id) {
        int i = indexOf(id);
        return i >= 0 ? EMOJI[i] : EMOJI[indexOf(DEFAULT_ACTION)];
    }

    public static String label(String id) {
        int i = indexOf(id);
        return i >= 0 ? LABELS[i] : LABELS[indexOf(DEFAULT_ACTION)];
    }

    public static String shortLabel(String id) {
        int i = indexOf(id);
        return i >= 0 ? SHORT[i] : SHORT[indexOf(DEFAULT_ACTION)];
    }
}
