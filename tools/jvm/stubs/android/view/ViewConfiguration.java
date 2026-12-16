package android.view;

/** 테스트용 설정값 — 기기와 같은 500ms 롱프레스. */
public class ViewConfiguration {

    public static int getLongPressTimeout() {
        return 500;
    }

    public static int getScaledTouchSlop() {
        return 8;
    }
}
