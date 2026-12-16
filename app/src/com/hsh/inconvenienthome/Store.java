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

    // ── 홈 요소의 자리 ───────────────────────────────────
    /** 홈 요소 하나를 정규화 좌표로 옮겨 기억한다. */
    public static void move(Context c, String id, float x, float y) {
        Core.call("home.move\n" + id + "\n" + f(x) + "\n" + f(y));
        save(c);
    }

    /** 손으로 옮긴 자리를 모두 지워 처음 배치로 돌린다. */
    public static void resetLayout(Context c) {
        Core.call("home.resetLayout");
        save(c);
    }

    /** 원형 시계를 켠다 — 이미 켜져 있어도 그대로다(끄기는 휴지통으로만, v1.0.7). */
    public static boolean showBigClock(Context c) {
        String r = Core.call("home.setBigClock\n1");
        save(c);
        return "1".equals(r);
    }

    /** 원형 시계를 끈다 — 시계를 꾹 끌어 휴지통에 버렸을 때. */
    public static boolean hideBigClock(Context c) {
        String r = Core.call("home.setBigClock\n0");
        save(c);
        return "1".equals(r);
    }

    /** 원형 시계의 크기 배율을 기억한다 — 핀치를 놓을 때 한 번 부른다. */
    public static void scaleClock(Context c, float scale) {
        Core.setClockScale(scale);
        save(c);
    }

    private static String f(float v) {
        return String.format(java.util.Locale.US, "%.4f", v);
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

    /** 설정 화면에 보이는 지금 글꼴 이름. */
    public static String fontLabel(Context c) {
        String s = Core.fontLabel();
        return s.isEmpty() ? Prefs.font(c) : s;
    }
}
