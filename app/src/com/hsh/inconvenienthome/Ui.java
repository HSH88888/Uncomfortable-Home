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

    private static Typeface sGothic, sSerif;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static float sp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics());
    }

    public static boolean serif(Context c) {
        return Prefs.FONT_SERIF.equals(Prefs.font(c));
    }

    /** 설정에 따라 고딕(Pretendard) 또는 명조(나눔명조). 없으면 시스템 글꼴. */
    public static Typeface tf(Context c) {
        if (serif(c)) {
            if (sSerif == null) sSerif = asset(c, "fonts/NanumMyeongjo.ttf", Typeface.SERIF);
            return sSerif;
        }
        if (sGothic == null) sGothic = asset(c, "fonts/Pretendard.otf", Typeface.SANS_SERIF);
        return sGothic;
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
