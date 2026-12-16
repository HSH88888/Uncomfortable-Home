package com.hsh.inconvenienthome;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 흑백 화면을 그리는 데 쓰는 공통 도구 — 색, dp, 글꼴, 글자 뷰. */
public final class Ui {
    public static final int BG = 0xFF000000;
    public static final int FG = 0xFFFFFFFF;
    public static final int DIM = 0xFF666666;
    public static final int MID = 0xFF999999;
    /**
     * 원형 시계에 가려 지금은 누를 수 없는 요소의 회색 — v1.0.5.
     *
     * <p>흰색({@link #FG})과 한눈에 갈라지되 어둡지 않게 0x80 (중간 회색).
     * {@link #DIM} 은 "추가" 칸의 원래 색이라 가려졌을 때와 구별되지 않고,
     * 검은 바탕에서 0x66 은 너무 어두워 눈에 잘 띄지 않는다.
     */
    public static final int BLOCKED = 0xFF808080;

    private static final java.util.HashMap<String, Typeface> sCache = new java.util.HashMap<>();

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static float sp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics());
    }

    /** 1dp 가 몇 px 인가 — 엔진에 화면을 알려 줄 때 쓴다. */
    public static float density(Context c) {
        return c.getResources().getDisplayMetrics().density;
    }

    /** 1sp 가 몇 px 인가. */
    public static float scaledDensity(Context c) {
        return c.getResources().getDisplayMetrics().scaledDensity;
    }

    /** 지금 글꼴 id — gothic · serif · mono · pen · round. */
    public static String fontId(Context c) {
        return Prefs.font(c);
    }

    public static boolean serif(Context c) {
        return Prefs.FONT_SERIF.equals(Prefs.font(c));
    }

    /** 설정에 따라 다섯 글꼴 중 하나. 없으면 시스템 글꼴. */
    public static Typeface tf(Context c) {
        String id = Prefs.font(c);
        Typeface t = sCache.get(id);
        if (t == null) {
            t = load(c, id);
            sCache.put(id, t);
        }
        return t;
    }

    private static Typeface load(Context c, String id) {
        if (Prefs.FONT_SERIF.equals(id)) {
            return asset(c, "fonts/NanumMyeongjo.ttf", Typeface.SERIF);
        }
        if (Prefs.FONT_MONO.equals(id)) {
            return asset(c, "fonts/D2Coding.ttf", Typeface.MONOSPACE);
        }
        if (Prefs.FONT_PEN.equals(id)) {
            return asset(c, "fonts/Gaegu.ttf", Typeface.SANS_SERIF);
        }
        if (Prefs.FONT_ROUND.equals(id)) {
            return asset(c, "fonts/Jua.ttf", Typeface.SANS_SERIF);
        }
        return asset(c, "fonts/Pretendard.otf", Typeface.SANS_SERIF);
    }

    private static Typeface asset(Context c, String path, Typeface fallback) {
        try {
            return Typeface.createFromAsset(c.getAssets(), path);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static TextView tv(Context c, float sizeSp, int color) {
        TextView v = new TextView(c);
        v.setTextColor(color);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        v.setTypeface(tf(c));
        v.setBackgroundColor(BG);
        v.setIncludeFontPadding(false);
        return v;
    }

    public static TextView tv(Context c, String text, float sizeSp, int color) {
        TextView v = tv(c, sizeSp, color);
        v.setText(text);
        return v;
    }

    /** 1dp 흰 가로선. */
    public static View line(Context c) {
        return line(c, FG);
    }

    public static View line(Context c, int color) {
        View v = new View(c);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1)));
        return v;
    }

    /** 누를 수 있는 글자 줄 — 패딩과 최소 높이를 준다. */
    public static TextView row(Context c, String text, float sizeSp, int color) {
        TextView v = tv(c, text, sizeSp, color);
        v.setPadding(dp(c, 20), dp(c, 15), dp(c, 20), dp(c, 15));
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return v;
    }

    public static EditText edit(Context c, String hint, float sizeSp) {
        EditText e = new EditText(c);
        e.setBackgroundColor(BG);
        e.setTextColor(FG);
        e.setHintTextColor(DIM);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        e.setTypeface(tf(c));
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setPadding(dp(c, 20), dp(c, 14), dp(c, 20), dp(c, 14));
        e.setBackground(null);
        return e;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(BG);
        return l;
    }

    public static LinearLayout bar(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setBackgroundColor(BG);
        return l;
    }

    /** 같은 무게로 나뉘는 글자 버튼. */
    public static TextView cell(Context c, String text, float sizeSp, int color) {
        TextView v = tv(c, text, sizeSp, color);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(c, 14), 0, dp(c, 14));
        v.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return v;
    }
}
