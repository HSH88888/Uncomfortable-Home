package com.hsh.inconvenienthome;

/**
 * 원형 시계의 <b>원</b> 판정 — v1.0.5.
 *
 * <p>v1.0.4 까지는 원형 시계를 원을 감싸는 정사각형 전체로 잡았다. 그래서 원 바깥
 * 네 모서리의 빈 여백까지 시계가 터치를 가로채, 그 자리에 놓인 아이콘을 누르면
 * 아이콘 대신 시계가 꺼졌다. 이제 터치({@link HomeView#hitBox})와 가려짐 표시
 * ({@link HomeView#coveredByClock})가 <b>같은 셈</b>을 쓰도록 이 한 곳에 모았다 —
 * 회색으로 그려진 요소는 정말로 눌리지 않고, 눌리는 요소는 회색이 아니다.
 *
 * <p>Android 클래스를 쓰지 않는 순수 Java 라 PC JVM 테스트(`tools/jvm-test.sh`)가
 * 직접 부를 수 있다.
 */
public final class Cover {

    private Cover() {}

    /**
     * 요소의 자리(왼쪽 x, 위 y, 너비 w, 높이 h — 화면 픽셀)가 그리는 원을
     * {@code out} 에 {@code [중심 x, 중심 y, 반지름]} 으로 담는다.
     *
     * <p>{@code HomeView.drawClockFace} 가 그리는 원과 같은 자리다:
     * 중심은 사각형의 한가운데, 반지름은 짧은 변의 절반(정사각형이면 지름의 절반).
     */
    public static void circle(float x, float y, float w, float h, float[] out) {
        out[0] = x + w / 2f;
        out[1] = y + h / 2f;
        out[2] = Math.min(w, h) / 2f;
    }

    /** (px, py) 가 원 안쪽인가 — 테두리 위도 안쪽으로 본다. */
    public static boolean inside(float[] circle, float px, float py) {
        float dx = px - circle[0];
        float dy = py - circle[1];
        return dx * dx + dy * dy <= circle[2] * circle[2];
    }

    /** 반지름이 0 이거나 자리가 비어 있으면 아무것도 잡지 않는다. */
    public static boolean usable(float[] circle) {
        return circle[2] > 0f;
    }
}
