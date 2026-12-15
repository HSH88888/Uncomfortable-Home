package com.hsh.inconvenienthome;

import android.content.Context;

/**
 * 문서 한 장을 기기에 맡기는 곳 — 엔진이 준 글자를 그대로 SharedPreferences 에 넣고,
 * 바뀌면 홈 위젯을 다시 그린다. 계산은 여기서 하지 않는다.
 */
public final class Store {

    private Store() {}

    public static void init(Context c) {
        Core.load(Prefs.sp(c).getString("doc", ""));
        // 글꼴은 화면이 매 프레임 읽으므로 엔진 값를 여기에 한 번 옮겨 둔다.
        String f = Core.call("settings.font");
        if (!Core.isError(f) && f.length() > 0) Prefs.setFont(c, f);
    }

    public static void save(Context c) {
        String doc = Core.dump();
        if (Core.isError(doc)) return;
        Prefs.sp(c).edit().putString("doc", doc).apply();
        HomeWidget.refresh(c);
    }

    public static void add(Context c, String text) {
        Core.call("todo.add\n" + text);
        save(c);
    }

    public static void update(Context c, int index, String text) {
        Core.call("todo.update\n" + index + "\n" + text);
        save(c);
    }

    public static void complete(Context c, int index) {
        Core.call("todo.complete\n" + index);
        save(c);
    }

    public static void remove(Context c, int index) {
        Core.call("todo.remove\n" + index);
        save(c);
    }

    public static void restore(Context c, int index) {
        Core.call("todo.restore\n" + index);
        save(c);
    }

    public static void removeDone(Context c, int index) {
        Core.call("todo.removeDone\n" + index);
        save(c);
    }

    public static void clearDone(Context c) {
        Core.call("todo.clearDone");
        save(c);
    }

    public static void addMemo(Context c, String key, String text) {
        Core.call("memo.add\n" + key + "\n" + text);
        save(c);
    }

    public static void removeMemo(Context c, String key, int index) {
        Core.call("memo.remove\n" + key + "\n" + index);
        save(c);
    }

    public static String font(Context c) {
        String f = Core.call("settings.font");
        return Core.isError(f) ? Prefs.FONT_GOTHIC : f;
    }

    public static String toggleFont(Context c) {
        String f = Core.call("settings.toggleFont");
        save(c);
        if (Core.isError(f)) return Prefs.font(c);
        Prefs.setFont(c, f);
        return f;
    }
}
