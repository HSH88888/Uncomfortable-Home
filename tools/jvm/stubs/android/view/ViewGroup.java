package android.view;

import android.content.Context;

/** 테스트용 ViewGroup — 레이아웃 값만 있으면 된다. */
public class ViewGroup extends View {

    public ViewGroup(Context c) {
        super(c);
    }

    public static class LayoutParams {

        public static final int MATCH_PARENT = -1;
        public static final int WRAP_CONTENT = -2;

        public LayoutParams(int w, int h) {
        }
    }
}
