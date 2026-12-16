package android.widget;

import android.content.Context;
import android.view.ViewGroup;

/** 테스트용 글자 뷰 — 화면 구성만 흉내낸다. */
public class TextView extends ViewGroup {

    public TextView(Context c) {
        super(c);
    }

    public void setText(CharSequence text) {
    }

    public void setTextColor(int color) {
    }

    public void setTextSize(int unit, float size) {
    }

    public void setTypeface(android.graphics.Typeface tf) {
    }

    public void setIncludeFontPadding(boolean on) {
    }

    public void setPadding(int l, int t, int r, int b) {
    }

    public void setGravity(int g) {
    }

    public void setHint(CharSequence hint) {
    }

    public void setHintTextColor(int color) {
    }

    public void setInputType(int type) {
    }

    /** 기기의 Drawable 인자는 쓰지 않는다 — {@code null} 이면 배경을 지우는 것과 같다. */
    public void setBackground(Object d) {
    }
}
