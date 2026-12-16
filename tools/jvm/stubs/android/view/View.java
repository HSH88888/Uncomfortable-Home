package android.view;

import android.content.Context;
import android.graphics.Canvas;

/**
 * 테스트용 View — 화면 크기를 테스트가 정하고, {@code draw()} 가 {@code onDraw} 를 부른다.
 *
 * <p>기기의 측정·배치(layout) 대신 {@link #size(int, int)} 를 쓴다.
 */
public class View {

    private final Context context;
    private int width;
    private int height;

    public View(Context c) {
        context = c;
    }

    public Context getContext() {
        return context;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** 테스트가 화면 크기를 정한다 — 기기의 layout 대신. */
    public void size(int w, int h) {
        int ow = width;
        int oh = height;
        width = w;
        height = h;
        onSizeChanged(w, h, ow, oh);
    }

    public void draw(Canvas cv) {
        onDraw(cv);
    }

    public void setBackgroundColor(int color) {
    }

    public void setLayoutParams(ViewGroup.LayoutParams p) {
    }

    public void invalidate() {
    }

    public void postInvalidate() {
    }

    public boolean performHapticFeedback(int constant) {
        return true;
    }

    protected void onSizeChanged(int w, int h, int ow, int oh) {
    }

    protected void onDraw(Canvas cv) {
    }

    public boolean onTouchEvent(MotionEvent e) {
        return false;
    }
}
