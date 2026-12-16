package android.graphics;

import android.content.res.AssetManager;

/** 테스트용 글꼴 — 폭은 {@link android.text.TextPaint} 가 어림한다. */
public class Typeface {

    public static final Typeface DEFAULT = new Typeface();
    public static final Typeface SANS_SERIF = new Typeface();
    public static final Typeface SERIF = new Typeface();
    public static final Typeface MONOSPACE = new Typeface();

    public static Typeface createFromAsset(AssetManager assets, String path) {
        return DEFAULT;
    }
}
