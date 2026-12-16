package android.view;

import android.content.Context;

/**
 * 테스트용 두 손가락 인식기 — 흉내내지 않는다.
 *
 * <p>시계 크기는 엔진 명령(`home.scaleClock`)으로 바꿔 확인하므로, 여기서는 아무 사건도
 * 시작되지 않게 {@code false} 만 돌려준다.
 */
public class ScaleGestureDetector {

    public interface OnScaleGestureListener {
        boolean onScale(ScaleGestureDetector detector);

        boolean onScaleBegin(ScaleGestureDetector detector);

        void onScaleEnd(ScaleGestureDetector detector);
    }

    public static class SimpleOnScaleGestureListener implements OnScaleGestureListener {
        public boolean onScale(ScaleGestureDetector detector) {
            return false;
        }

        public boolean onScaleBegin(ScaleGestureDetector detector) {
            return true;
        }

        public void onScaleEnd(ScaleGestureDetector detector) {
        }
    }

    public ScaleGestureDetector(Context c, OnScaleGestureListener listener) {
    }

    public boolean onTouchEvent(MotionEvent e) {
        return false;
    }

    public float getScaleFactor() {
        return 1f;
    }
}
