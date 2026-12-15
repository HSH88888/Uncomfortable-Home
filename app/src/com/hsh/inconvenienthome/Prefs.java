package com.hsh.inconvenienthome;

import android.content.Context;
import android.content.SharedPreferences;

/** 앱 설정 — 지금은 글꼴 하나. */
public final class Prefs {
    public static final String FONT_GOTHIC = "gothic";
    public static final String FONT_SERIF = "serif";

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

    public static boolean toggleFont(Context c) {
        boolean now = FONT_SERIF.equals(font(c));
        setFont(c, now ? FONT_GOTHIC : FONT_SERIF);
        return !now;
    }
}
