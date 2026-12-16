package com.hsh.inconvenienthome;

/**
 * 원형 시계의 <b>원</b> 판정 — v1.0.6.
 *
 * <p>v1.0.4 까지는 원형 시계를 원을 감싸는 정사각형 전체로 잡았다. 그래서 원 바깥
 * 네 모서리의 빈 여백까지 시계가 터치를 가로채, 그 자리에 놓인 아이콘을 누르면
 * 아이콘 대신 시계가 꺼졌다. v1.0.5 에서 터치({@link HomeView#hitBox})와 가려짐 표시
 * ({@link HomeView#coveredByClock})가 <b>같은 셈</b>을 쓰도록 이 한 곳에 모았다.
 *
 * <p>v1.0.6 — 가려짐 판정을 요소의 <b>칸</b>이 아니라 <b>실제로 보이는 글자·아이콘 영역</b>
 * 으로 바꿨다. 칸(할 일 한 칸은 화면 절반 폭)의 한가운데만 보던 때는, 시계가 칸 한가운데를
 * 덮고 글자는 왼쪽에 남아 있어도 글자가 회색이 되고 그 자리를 눌러도 눌리지 않았다.
 * 이제 글자가 놓인 사각형({@link #overlapsRect})과 원이 조금이라도 겹치면 회색이고
 * 그 요소는 눌리지 않는다 — <b>회색이면 절대 안 눌리고, 시계와 겹치면 무조건 회색</b>.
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

    /**
     * 원과 사각형이 겹치는가 — 사각형의 변에 스치기만 해도 겹친다.
     *
     * <p>원의 중심에서 사각형까지 가장 가까운 점을 찾아 그 거리를 반지름과 견준다
     * (중심이 사각형 안이면 가장 가까운 점이 곧 중심이라 거리 0 → 겹침).
     * 그래서 사각형이 원을 통째로 품은 경우, 원이 사각형을 통째로 품은 경우,
     * 변만 스치는 경우가 모두 "겹침"으로 나온다.
     *
     * <p>자리가 뒤집혀 와도(오른쪽 &lt; 왼쪽) 바로잡아 본다. 반지름이 0 인 원은
     * 아무것도 덮지 않는다({@link #usable}).
     */
    public static boolean overlapsRect(float[] circle, float l, float t, float r, float b) {
        if (!usable(circle)) return false;
        if (r < l) {
            float sw = l;
            l = r;
            r = sw;
        }
        if (b < t) {
            float sw = t;
            t = b;
            b = sw;
        }
        float nx = clamp(circle[0], l, r);
        float ny = clamp(circle[1], t, b);
        float dx = nx - circle[0];
        float dy = ny - circle[1];
        return dx * dx + dy * dy <= circle[2] * circle[2];
    }

    /** 반지름이 0 이거나 자리가 비어 있으면 아무것도 잡지 않는다. */
    public static boolean usable(float[] circle) {
        return circle[2] > 0f;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
