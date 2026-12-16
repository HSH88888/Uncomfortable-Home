package android.graphics;

/** 테스트용 붓 — 색·모양만 기억한다. */
public class Paint {

    public static final int ANTI_ALIAS_FLAG = 1;

    public enum Style {FILL, STROKE, FILL_AND_STROKE}

    public enum Cap {BUTT, ROUND, SQUARE}

    public enum Align {LEFT, CENTER, RIGHT}

    private int color = 0xFFFFFFFF;
    private Style style = Style.FILL;
    private float strokeWidth = 0f;
    private Cap cap = Cap.BUTT;
    private Typeface typeface = Typeface.DEFAULT;

    public Paint() {
    }

    public Paint(int flags) {
    }

    public void setColor(int c) {
        color = c;
    }

    public int getColor() {
        return color;
    }

    public void setStyle(Style s) {
        style = s;
    }

    public Style getStyle() {
        return style;
    }

    public void setStrokeWidth(float w) {
        strokeWidth = w;
    }

    public float getStrokeWidth() {
        return strokeWidth;
    }

    public void setStrokeCap(Cap c) {
        cap = c;
    }

    public Cap getStrokeCap() {
        return cap;
    }

    public void setTypeface(Typeface t) {
        typeface = t;
    }

    public Typeface getTypeface() {
        return typeface;
    }

    public void setAntiAlias(boolean on) {
    }
}
