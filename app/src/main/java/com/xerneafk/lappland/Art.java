package com.xerneafk.lappland;

/** Пути к нарисованным стикерам и аватаркам. */
public final class Art {
    private Art() {}

    public static final String[] AVATAR_IDS = {"lap1", "lap2", "lap3", "lap4", "lap5"};

    public static boolean isPresetAvatar(String id) {
        for (String a : AVATAR_IDS) if (a.equals(id)) return true;
        return false;
    }

    public static String normalizeAvatar(String id) {
        if (id == null) return "lap1";
        if ("custom".equals(id)) return "custom";
        if (isPresetAvatar(id)) return id;
        // старые эмодзи-аватарки из версии 1.0
        return "lap1";
    }

    public static int avatarRes(String id) {
        if ("lap2".equals(id)) return R.drawable.ava_lap2;
        if ("lap3".equals(id)) return R.drawable.ava_lap3;
        if ("lap4".equals(id)) return R.drawable.ava_lap4;
        if ("lap5".equals(id)) return R.drawable.ava_lap5;
        if ("custom".equals(id)) return R.drawable.ava_custom;
        if ("empty".equals(id)) return R.drawable.ava_empty;
        return R.drawable.ava_lap1;
    }

    public static int actionSticker(String id) {
        if ("tiktok".equals(id)) return R.drawable.act_tiktok;
        if ("cs2".equals(id)) return R.drawable.act_cs2;
        if ("music".equals(id)) return R.drawable.act_music;
        if ("sleep".equals(id)) return R.drawable.act_sleep;
        if ("think".equals(id)) return R.drawable.act_think;
        if ("cry".equals(id)) return R.drawable.act_cry;
        if ("poop".equals(id)) return R.drawable.act_poop;
        if ("smoke".equals(id)) return R.drawable.act_smoke;
        if ("eat".equals(id)) return R.drawable.act_eat;
        if ("game".equals(id)) return R.drawable.act_game;
        if ("study".equals(id)) return R.drawable.act_study;
        if ("walk".equals(id)) return R.drawable.act_walk;
        if ("shower".equals(id)) return R.drawable.act_shower;
        if ("chill".equals(id)) return R.drawable.act_chill;
        if ("busy".equals(id)) return R.drawable.act_busy;
        // пользовательские статусы и неизвестные id с чужих устройств
        return R.drawable.act_custom;
    }
}
