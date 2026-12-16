package android.view;

/** 테스트용 손가락 사건 — {@link #obtain} 으로 만든다. */
public class MotionEvent {

    public static final int ACTION_DOWN = 0;
    public static final int ACTION_UP = 1;
    public static final int ACTION_MOVE = 2;
    public static final int ACTION_CANCEL = 3;
    public static final int ACTION_POINTER_DOWN = 5;
    public static final int ACTION_POINTER_UP = 6;

    private final int action;
    private final float x;
    private final float y;
    private final long time;

    private MotionEvent(int action, float x, float y, long time) {
        this.action = action;
        this.x = x;
        this.y = y;
        this.time = time;
    }

    /** 테스트가 손가락을 만든다 — 기기의 obtain 과 달리 인자 순서가 단순하다. */
    public static MotionEvent obtain(int action, float x, float y, long time) {
        return new MotionEvent(action, x, y, time);
    }

    public int getActionMasked() {
        return action;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public long getEventTime() {
        return time;
    }
}
