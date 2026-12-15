package com.hsh.inconvenienthome;

import android.content.Context;
import android.content.SharedPreferences;

/** 앱 설정 — 지금은 글꼴 하나. */
public final class Prefs {
    /** 다섯 글꼴 — 순서는 엔진(store.rs Font::next)과 같다. */
    public static final String FONT_GOTHIC = "gothic";
    public static final String FONT_SERIF = "serif";
    public static final String FONT_MONO = "mono";
    public static final String FONT_PEN = "pen";
    public static final String FONT_ROUND = "round";

    private static final String NAME = "ihome";

    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String font(Context c) {
        return sp(c).getString("font", FONT_GOTHIC);
    }

    public static void setFont(Context c, String value) {
        sp(c).edit().putString("font", value).apply();
    }

    /** 고딕 → 명조 → 타자 → 손글씨 → 둥근 → 고딕. */
    public static boolean toggleFont(Context c) {
        String now = font(c);
        String[] order = {FONT_GOTHIC, FONT_SERIF, FONT_MONO, FONT_PEN, FONT_ROUND};
        int i = 0;
        for (int k = 0; k < order.length; k++) {
            if (order[k].equals(now)) i = k;
        }
        setFont(c, order[(i + 1) % order.length]);
        return i == 0;
    }
}
