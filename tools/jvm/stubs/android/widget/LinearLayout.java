package android.widget;

import android.content.Context;
import android.view.ViewGroup;

/** 테스트용 줄 세우기 — 방향만 있으면 된다. */
public class LinearLayout extends ViewGroup {

    public static final int HORIZONTAL = 0;
    public static final int VERTICAL = 1;

    public LinearLayout(Context c) {
        super(c);
    }

    public void setOrientation(int o) {
    }

    public static class LayoutParams extends ViewGroup.LayoutParams {
        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(w, h);
        }
    }
}
