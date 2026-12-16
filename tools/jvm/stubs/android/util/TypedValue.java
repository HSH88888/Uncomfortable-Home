package android.util;

import android.content.res.DisplayMetrics;

/** 테스트용 단위 변환 — 밀도만 곱한다. */
public class TypedValue {

    public static final int COMPLEX_UNIT_DIP = 1;
    public static final int COMPLEX_UNIT_SP = 2;

    public static float applyDimension(int unit, float value, DisplayMetrics m) {
        if (unit == COMPLEX_UNIT_DIP) return value * m.density;
        if (unit == COMPLEX_UNIT_SP) return value * m.scaledDensity;
        return value;
    }
}
