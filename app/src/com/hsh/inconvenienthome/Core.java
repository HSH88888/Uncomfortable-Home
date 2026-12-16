package com.hsh.inconvenienthome;

/**
 * 순수 Rust 엔진(libihcore.so)으로 가는 얇은 다리.
 *
 * <p>이 클래스는 명령 줄을 만들어 보내고 답을 나누는 일만 한다. 판단은 전부 Rust 가 한다
 * (rust/ih-core). 엔진을 읽지 못하면 화면에 그 사실만 알리고, 대신 계산하지 않는다.
 */
public final class Core {

    private static boolean tried;
    private static boolean loaded;

    private Core() {}

    public static synchronized boolean ok() {
        if (!tried) {
            tried = true;
            try {
                System.loadLibrary("ihcore");
                loaded = true;
            } catch (Throwable t) {
                loaded = false;
            }
        }
        return loaded;
    }

    /** 명령 하나 → 답 하나. 실패는 "err\t이유" 로 온다. */
    public static String call(String cmd) {
        if (!ok()) return "err\t엔진(libihcore.so)을 읽지 못했습니다";
        try {
            String r = nativeCall(cmd);
            return r == null ? "" : r;
        } catch (Throwable t) {
            return "err\t" + t.getClass().getSimpleName();
        }
    }

    public static String[] lines(String text) {
        if (text == null || text.isEmpty()) return new String[0];
        return text.split("\n", -1);
    }

    public static boolean isError(String s) {
        return s != null && s.startsWith("err\t");
    }

    public static String errorText(String s) {
        return isError(s) ? s.substring(4) : s;
    }

    // ── 문서 ────────────────────────────────────────────
    public static void load(String blob) {
        call("load\n" + (blob == null ? "" : blob));
    }

    public static String dump() {
        return call("dump");
    }

    // ── 화면에 그릴 줄 ───────────────────────────────────
    public static String[] homeRows() {
        return lines(call("home.rows"));
    }

    /**
     * 홈 요소 전부 — 엔진이 자리(정규화 좌표)와 글자를 정해 준다.
     *
     * <p>줄 하나는 {@code id \t kind \t x \t y \t w \t h \t by \t align \t size \t dim \t text \t sub}.
     */
    public static String[] homeLayout(int w, int h, float density, float spDensity, long millis,
                                      int tzMinutes) {
        return lines(call("home.layout\n" + w + "\n" + h + "\n" + f(density) + "\n"
                + f(spDensity) + "\n" + millis + "\n" + tzMinutes));
    }

    private static String f(float v) {
        return String.format(java.util.Locale.US, "%.3f", v);
    }

    public static String[] todoLines() {
        return lines(call("todo.list"));
    }

    public static String[] doneLines() {
        return lines(call("done.list"));
    }

    public static String clock(long millis, int tzMinutes) {
        return call("clock\n" + millis + "\n" + tzMinutes);
    }

    public static String duration(long seconds) {
        return call("clock.duration\n" + seconds);
    }

    /** 첫 줄 "H\t2026 12월\t15", 그다음이 7칸씩 주 줄. */
    public static String[] calendar(int year, int month, long millis, int tzMinutes) {
        return lines(call("cal.month\n" + year + "\n" + month + "\n" + millis + "\n" + tzMinutes));
    }

    public static String[] memos(String key) {
        return lines(call("memo.list\n" + key));
    }

    // ── 목록 ────────────────────────────────────────────
    /**
     * 원본 줄들을 넘기면 머리글("H\t초성")과 문단("I\t이름 · 이름") 줄이 돌아온다.
     */
    public static String[] apps(String query, String rawLines) {
        return lines(call("apps\n" + query + "\n" + rawLines));
    }

    public static String[] calls(long millis, int tzMinutes, String rawLines) {
        return lines(call("calls\n" + millis + "\n" + tzMinutes + "\n" + rawLines));
    }

    public static String[] contacts(String rawLines) {
        return lines(call("contacts\n" + rawLines));
    }

    public static String[] threads(long millis, int tzMinutes, String rawLines) {
        return lines(call("sms.threads\n" + millis + "\n" + tzMinutes + "\n" + rawLines));
    }

    public static String[] messages(long millis, int tzMinutes, String rawLines) {
        return lines(call("sms.messages\n" + millis + "\n" + tzMinutes + "\n" + rawLines));
    }

    // ── 다이얼 ──────────────────────────────────────────
    public static String dialKey(String key) {
        return call("dial.key\n" + key);
    }

    public static String dialBack() {
        return call("dial.back");
    }

    public static String dialClear() {
        return call("dial.clear");
    }

    public static String dialText() {
        return call("dial.text");
    }

    public static String dialRaw() {
        return call("dial.raw");
    }

    /** 설정에 보이는 지금 글꼴 이름 — 고딕·명조·타자·손글씨·둥근. */
    public static String fontLabel() {
        String s = call("settings.fontLabel");
        return isError(s) ? "" : s;
    }

    // ── 원형 시계의 크기 ────────────────────────────────
    /** 시계 크기 배율 — 0.4 ~ 2.5. 저장은 하지 않고 엔진 안에서만 바꾼다(핀치 미리보기). */
    public static float setClockScale(float scale) {
        String s = call("home.scaleClock\n" + f4(scale));
        try {
            return Float.parseFloat(s.trim());
        } catch (Throwable t) {
            return clockScale();
        }
    }

    /** 지금 저장된 시계 크기 배율 — 모르면 1.0. */
    public static float clockScale() {
        String s = call("home.clockScale");
        try {
            return Float.parseFloat(s.trim());
        } catch (Throwable t) {
            return 1f;
        }
    }

    private static String f4(float v) {
        return String.format(java.util.Locale.US, "%.4f", v);
    }

    /// 기기 시간대(분) — 화면이 아니라 값만 넘긴다.
    public static int tzMinutes() {
        return java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60000;
    }

    public static String coreVersion() {
        if (!ok()) return "없음";
        try {
            String v = nativeVersion();
            return v == null ? "rust" : v;
        } catch (Throwable t) {
            return "rust";
        }
    }

    private static native String nativeCall(String cmd);

    private static native String nativeVersion();
}
