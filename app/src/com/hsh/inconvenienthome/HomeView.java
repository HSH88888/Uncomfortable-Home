package com.hsh.inconvenienthome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.ArrayList;

/**
 * 홈 화면 — 손글씨 메모지 그대로.
 *
 * <pre>
 *   회의        보안          ← 상단 63%: 2열 할 일 (마지막 칸은 "추가")
 *   온도        현관
 *   ───────────────────────
 *           화 16:42
 *   ───────────────────────
 *   달력      마이크     완료
 *   ───────────────────────
 *   전화     문자    카톡     ⋮⋮⋮
 * </pre>
 *
 * 아이콘도 색도 없다. 흰 글자와 1dp 선, 그리고 점 아홉 개뿐.
 *
 * <p>v1.0.1 부터는 칸에 묶이지 않는다 — 화면의 어떤 글자·선·점이든 꾹 눌러 끌면
 * 손가락을 따라 움직이고, 떼는 순간의 자리(정규화 좌표)가 엔진에 저장된다.
 * 기본 배치는 엔진(rust/ih-core {@code layout.rs})이 v1.0.0 그대로 계산해 주고,
 * 여기서는 그 좌표에 그리기만 한다.
 *
 * <p>v1.0.5 — 원형 시계({@code bigclock})는 <b>보이는 원 안쪽</b>만 터치로 잡고
 * ({@link Cover}), 그 원에 가려 눌리지 않는 요소는 회색({@link Ui#BLOCKED})으로 그린다.
 * 시계를 치우거나 끄면 곧바로 제 색으로 돌아온다.
 *
 * <p>v1.0.6 — ① 가려짐을 요소의 칸이 아니라 <b>실제 보이는 글자·아이콘 영역</b>으로 판정한다
 * ({@link #glyphRect} ↔ {@link Cover#overlapsRect}) — 회색과 터치 차단이 1:1 로 맞는다.
 * ② 제자리 꾹 누르기가 손가락 흔들림 때문에 끌기로 넘어가지 않도록 슬롭을 {@code 12dp} 로 넓혔다.
 * ③ 할 일을 끌고 있을 때만 화면 아래에 {@code 휴지통} 이 나타나, 그 위에 놓으면 그 할 일을 지운다.
 *
 * <p>v1.0.7 — 원형 시계는 <b>켜는 길과 끄는 길이 다르다</b>.
 * 시간({@code 화 16:42}) 글자를 짧게 누르면 켜지기만 하고(이미 켜져 있어도 그대로),
 * 원형 시계 자체를 짧게 눌러도 아무 일이 없다 — 실수로 사라지지 않는다.
 * 끄기는 <b>원형 시계를 꾹 끌어 휴지통에 버리는 것</b> 하나뿐이다(할 일과 같은 휴지통).
 */
public class HomeView extends View {

    public interface Host {
        void onAdd();

        void onComplete(int index);

        void onEdit(int index);

        void onCalendar();

        void onMic();

        void onDone();

        void onDialer();

        void onSms();

        void onKakao();

        void onAllApps();

        /** 화 16:42 를 짧게 눌렀다 — 원형 시계를 켠다(이미 켜져 있어도 그대로, 끄지 않는다). */
        void onShowBigClock();

        /** 원형 시계를 꾹 끌어 휴지통에 버렸다 — 그 시계를 끈다. */
        void onHideBigClock();

        /** 요소를 새 자리(정규화 좌표)로 옮겼다. */
        void onMove(String id, float x, float y);

        /** 할 일을 끌어다 휴지통에 놓았다 — 그 할 일을 지운다. */
        void onDeleteTodo(int index);

        /** 두 손가락으로 시계 크기를 바꿔 손을 뗐다 — 이 배율을 기억한다. */
        void onScaleBigClock(float scale);
    }

    /** 엔진이 정한 요소 하나 — 자리(정규화)와 글자. */
    private static final class Elem {
        String id;
        String kind;
        float x, y, w, h, by;
        boolean center;
        float size;
        boolean dim;
        String text = "";
        String sub = "";
    }

    private final Host host;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Elem> elems = new ArrayList<>();
    private final float[] box = new float[4];
    /** 원형 시계의 원 — [중심 x, 중심 y, 반지름] px. */
    private final float[] circle = new float[3];
    /** 지금 재는 요소의 실제 보이는 글자·아이콘 영역 — [왼쪽, 위, 오른쪽, 아래] px. */
    private final float[] glyph = new float[4];
    /** 휴지통의 지금 자리 — [왼쪽, 위, 오른쪽, 아래] px. */
    private final float[] trash = new float[4];

    private Typeface tf;
    private String fontId;

    // ── 끌기 ─────────────────────────────────────────────
    private Elem hit;
    private Elem dragElem;
    private float downX, downY;
    private float dragDx, dragDy;
    private float grabDx, grabDy;
    private long downAt;
    private boolean dragging;
    private final int longPressMs;
    /** 이만큼 움직여야 끌기로 본다 — 제자리 꾹 누르기는 이 안쪽 흔들림을 끌기로 보지 않는다. */
    private final float slop;

    // ── 휴지통 ───────────────────────────────────────────
    /** 점 메뉴(⋮⋮⋮) 3×3 의 간격·점 반지름 — 그리기와 가려짐 판정이 같은 값을 쓴다. */
    private static final float DOTS_PITCH_DP = 6.2f;
    private static final float DOTS_RAD_DP = 1.6f;
    /** 휴지통은 화면 아래 8% 띠의 가운데 — 끌고 있는 할 일이나 원형 시계가 있을 때만 보인다. */
    private static final float TRASH_H = 0.08f;
    private static final float TRASH_W = 0.46f;
    private static final float TRASH_MAX_W_DP = 210f;
    private static final float TRASH_BOTTOM = 0.98f;
    /** 지금 휴지통이 보이는가 — 할 일이나 원형 시계를 끌고 있을 때만. */
    private boolean trashOn;
    /** 손가락이 휴지통 위에 있는가 — 있으면 테두리가 굵어지고 "놓으면 삭제". */
    private boolean trashHot;
    /** 끌고 있는 할 일 번호 — 휴지통에 놓으면 이 번호를 지운다. 없으면 -1. */
    private int trashTodo = -1;

    // ── 시계 크기(두 손가락) ──────────────────────────────
    /** 엔진이 받아 주는 시계 배율의 범위 — store.rs 의 것과 같다. */
    private static final float CLOCK_MIN = 0.4f;
    private static final float CLOCK_MAX = 2.5f;

    private final ScaleGestureDetector scaleDetector;
    private boolean pinching;
    /** 핀치가 끝난 뒤 마지막 손가락을 뗄 때까지 탭·끌기를 막는다. */
    private boolean blocked;
    private float pinchStart = 1f;
    private float pinchAcc = 1f;
    private float pinchScale = 1f;

    public HomeView(Context c, Host host) {
        super(c);
        this.host = host;
        setBackgroundColor(Ui.BG);
        longPressMs = ViewConfiguration.getLongPressTimeout();
        // v1.0.6 — 12dp. 롱프레스 판정에 쓰던 2dp 는 손가락이 조금만 흔들려도 끌기로 넘어가
        // "제자리 꾹 누르면 [수정 · 삭제]" 가 자주 빗나갔다.
        slop = dp(12);
        scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector d) {
                if (bigClock() == null) return false; // 시계가 없으면 키울 것도 없다
                pinchStart = Core.clockScale();
                pinchAcc = 1f;
                pinchScale = pinchStart;
                pinching = true;
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector d) {
                pinchAcc *= d.getScaleFactor();
                float s = clamp(pinchStart * pinchAcc, CLOCK_MIN, CLOCK_MAX);
                if (Math.abs(s - pinchScale) < 0.002f) return true;
                pinchScale = s;
                // 엔진 안에서만 바꿔 바로 그린다 — 손을 떼야 기억에 남는다.
                Core.setClockScale(pinchScale);
                refresh();
                return true;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector d) {
                pinching = false;
                blocked = true;
                host.onScaleBigClock(pinchScale);
            }
        });
        refresh();
    }

    /** 지금 화면에 있는 원형 시계 요소 — 꺼져 있으면 null. */
    private Elem bigClock() {
        for (Elem e : elems) {
            if ("bigclock".equals(e.id)) return e;
        }
        return null;
    }

    private float dp(float v) {
        return Ui.dp(getContext(), v);
    }

    /** 엔진에서 지금의 자리·글자를 다시 받아 온다. */
    public void refresh() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        String[] lines = Core.homeLayout(w, h, Ui.density(getContext()),
                Ui.scaledDensity(getContext()), System.currentTimeMillis(), Core.tzMinutes());
        elems.clear();
        for (String line : lines) {
            if (line.isEmpty()) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 12) continue;
            Elem e = new Elem();
            e.id = f[0];
            e.kind = f[1];
            e.x = num(f[2]);
            e.y = num(f[3]);
            e.w = num(f[4]);
            e.h = num(f[5]);
            e.by = num(f[6]);
            e.center = "c".equals(f[7]);
            e.size = num(f[8]);
            e.dim = "1".equals(f[9]);
            e.text = f[10];
            e.sub = f[11];
            elems.add(e);
        }
        invalidate();
    }

    /** 시계를 5초마다 다시 그린다. 끌고 있는 동안에는 손대지 않는다. */
    public void tick() {
        if (!dragging) refresh();
    }

    private static float num(String s) {
        try {
            return Float.parseFloat(s);
        } catch (Throwable t) {
            return 0f;
        }
    }

    private void syncFont() {
        String id = Ui.fontId(getContext());
        if (tf == null || !id.equals(fontId)) {
            fontId = id;
            tf = Ui.tf(getContext());
            tp.setTypeface(tf);
            p.setTypeface(tf);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        refresh();
    }

    @Override
    protected void onDraw(Canvas cv) {
        syncFont();
        int w = getWidth();
        int h = getHeight();
        for (Elem e : elems) {
            if (e == dragElem) continue;
            drawElem(cv, e, 0f, 0f, w, h);
        }
        if (trashOn) drawTrash(cv, w, h);
        if (dragElem != null) {
            // 끌고 있는 요소는 맨 위에 그린다.
            drawElem(cv, dragElem, dragDx, dragDy, w, h);
        }
    }

    private void drawElem(Canvas cv, Elem e, float offX, float offY, int w, int h) {
        float x = e.x * w + offX;
        float y = e.y * h + offY;
        float ew = e.w * w;
        float eh = e.h * h;
        float by = e.by * h + offY;
        // 이 요소가 실제로 보이는 글자·아이콘 영역이 지금 원형 시계의 원과 겹치면 터치가 시계로 간다 — 회색으로.
        // 터치 판정(elemAt)도 같은 셈을 쓰므로, 회색으로 그린 요소는 반드시 눌리지 않고 그 반대도 같다(1:1).
        int color = coveredByClock(e, offX, offY) ? Ui.BLOCKED : (e.dim ? Ui.DIM : Ui.FG);

        if ("line".equals(e.kind)) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(color);
            p.setStrokeWidth(Math.max(1f, dp(1)));
            cv.drawLine(x, y, x + ew, y, p);
            return;
        }

        if ("dots".equals(e.kind)) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            float cx = x + ew / 2f;
            float cy = y + eh / 2f;
            float pitch = dp(DOTS_PITCH_DP);
            float rad = dotsRad();
            for (int gy = -1; gy <= 1; gy++) {
                for (int gx = -1; gx <= 1; gx++) {
                    cv.drawCircle(cx + gx * pitch, cy + gy * pitch, rad, p);
                }
            }
            return;
        }

        if ("bigclock".equals(e.kind)) {
            drawClockFace(cv, e, x, y, ew, eh);
            return;
        }

        tp.setTextSize(e.size);
        tp.setColor(color);
        tp.setTextAlign(e.center ? Paint.Align.CENTER : Paint.Align.LEFT);
        float tx = e.center ? x + ew / 2f : x;
        float room = Math.max(ew - dp(2), dp(24));
        CharSequence cut = TextUtils.ellipsize(e.text, tp, room, TextUtils.TruncateAt.END);
        cv.drawText(cut, 0, cut.length(), tx, by, tp);
    }

    /**
     * 검은 바탕에 얇은 흰 원 — 12시간 눈금(12·3·6·9 는 길고 굵게), 시침·분침, 중심점.
     * 원 아래에 작은 회색 날짜.
     *
     * <p>자리는 엔진이 정해 준 정사각형({@code e.size} = 지름)을 그대로 쓴다.
     * 두 손가락으로 키우면 이 사각형이 커지고, 원도 그 안에서 함께 커진다.
     */
    private void drawClockFace(Canvas cv, Elem e, float x, float y, float ew, float eh) {
        float cx = x + ew / 2f;
        float cy = y + eh / 2f;
        float r = Math.min(ew, eh) / 2f;
        float hair = Math.max(1f, r * 0.010f);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Ui.FG);
        // 바깥 원 — 1dp 남짓의 얇은 선
        p.setStrokeWidth(hair);
        cv.drawCircle(cx, cy, r - hair / 2f, p);

        // 12시간 눈금
        for (int h = 0; h < 12; h++) {
            double a = Math.toRadians(h * 30.0 - 90.0);
            boolean major = h % 3 == 0; // 12 · 3 · 6 · 9
            float inner = r * (major ? 0.74f : 0.85f);
            float outer = r * 0.92f;
            p.setStrokeWidth(major ? hair * 2.4f : hair);
            cv.drawLine(cx + (float) Math.cos(a) * inner, cy + (float) Math.sin(a) * inner,
                    cx + (float) Math.cos(a) * outer, cy + (float) Math.sin(a) * outer, p);
        }

        int hour = 0;
        int minute = 0;
        try {
            String[] hm = e.text.split(":");
            hour = Integer.parseInt(hm[0].trim()) % 12;
            minute = Integer.parseInt(hm[1].trim());
        } catch (Throwable ignored) {
        }
        double hourAng = Math.toRadians((hour + minute / 60.0) * 30.0 - 90.0);
        double minAng = Math.toRadians(minute * 6.0 - 90.0);

        p.setColor(Ui.FG);
        // 시침 — 굵고 짧게
        p.setStrokeWidth(Math.max(2f, r * 0.042f));
        cv.drawLine(cx, cy,
                cx + (float) Math.cos(hourAng) * r * 0.46f,
                cy + (float) Math.sin(hourAng) * r * 0.46f, p);
        // 분침 — 가늘고 길게
        p.setStrokeWidth(Math.max(1.2f, r * 0.018f));
        cv.drawLine(cx, cy,
                cx + (float) Math.cos(minAng) * r * 0.76f,
                cy + (float) Math.sin(minAng) * r * 0.76f, p);
        // 중심점
        p.setStyle(Paint.Style.FILL);
        cv.drawCircle(cx, cy, Math.max(1.8f, r * 0.026f), p);

        // 원 아래 — 작은 회색 날짜
        if (!e.sub.isEmpty()) {
            tp.setTypeface(tf);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(Ui.MID);
            tp.setTextSize(Math.max(dp(11), Math.min(dp(15), r * 0.12f)));
            cv.drawText(e.sub, cx, y + eh + dp(6) - tp.ascent(), tp);
        }
    }

    // ── 손가락 ───────────────────────────────────────────
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        syncFont();
        // 두 손가락 핀치를 먼저 본다 — 시계가 켜져 있을 때만 시작된다.
        scaleDetector.onTouchEvent(e);
        int action = e.getActionMasked();
        if (pinching) {
            // 크기를 바꾸는 중 — 한 손가락 끌기나 탭은 하지 않는다.
            clearDrag();
            if (action == MotionEvent.ACTION_CANCEL) {
                pinching = false;
                blocked = true;
            }
            return true;
        }
        if (blocked) {
            // 핀치가 끝난 뒤 마지막 손가락이 떨어질 때까지 아무것도 하지 않는다.
            clearDrag();
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                blocked = false;
            }
            return true;
        }
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                downX = e.getX();
                downY = e.getY();
                downAt = e.getEventTime();
                hit = elemAt(downX, downY);
                dragging = false;
                dragElem = null;
                dragDx = 0f;
                dragDy = 0f;
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                // 두 번째 손가락 — 핀치가 아니어도 이번 터치는 탭·끌기로 보지 않는다.
                blocked = true;
                clearDrag();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                float dist = (float) Math.hypot(dx, dy);
                long held = e.getEventTime() - downAt;
                if (!dragging && hit != null && dragElem == null) {
                    // 꾹 눌렀다 slop(12dp) 밖으로 끌거나, 잠깐 눌러도 그만큼 크게 움직이면 끌기로 본다.
                    // v1.0.6 — 롱프레스 뒤에도 2dp 만 움직이면 끌기로 넘어가 제자리 꾹 누르기가
                    // 빗나가던 것을 slop 하나로 맞췄다. slop 안쪽 흔들림은 끌기가 아니라 꾹 누르기다.
                    if (dist > slop && held >= 180) {
                        startDrag();
                    }
                }
                if (dragging && dragElem != null) {
                    dragTo(e.getX() - grabDx, e.getY() - grabDy);
                    updateTrash(e.getX(), e.getY());
                    return true;
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                float dist = (float) Math.hypot(dx, dy);
                long held = e.getEventTime() - downAt;
                if (dragging && dragElem != null) {
                    if (trashOn && inTrash(e.getX(), e.getY())) {
                        // 휴지통 위에서 손을 뗐다 — 옮기지 않고 버린다(onMove 는 부르지 않는다).
                        boolean clock = isBigClock(dragElem);
                        int idx = clock ? -1 : (trashTodo >= 0 ? trashTodo : todoIndex(dragElem.id));
                        clearDrag();
                        if (clock) {
                            // 원형 시계를 버렸다 — 시계를 끈다(v1.0.7).
                            host.onHideBigClock();
                        } else if (idx >= 0) {
                            host.onDeleteTodo(idx);
                        }
                        return true;
                    }
                    float nx = (dragElem.x * getWidth() + dragDx) / getWidth();
                    float ny = (dragElem.y * getHeight() + dragDy) / getHeight();
                    String id = dragElem.id;
                    clearDrag();
                    host.onMove(id, nx, ny);
                    return true;
                }
                Elem tapped = hit;
                clearDrag();
                if (dist <= slop) {
                    if (held >= longPressMs) {
                        longTap(tapped);
                    } else {
                        tap(downX, downY);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                clearDrag();
                return true;
            }
            default:
                return super.onTouchEvent(e);
        }
    }

    private void clearDrag() {
        dragging = false;
        dragElem = null;
        hit = null;
        dragDx = 0f;
        dragDy = 0f;
        trashTodo = -1;
        if (trashOn || trashHot) {
            trashOn = false;
            trashHot = false;
            invalidate();
        }
    }

    /** 방금 꾹 눌러 잡은 요소로 끌기를 시작한다 — 할 일이나 원형 시계면 휴지통을 펼친다. */
    private void startDrag() {
        dragging = true;
        dragElem = hit;
        grabDx = downX - dragElem.x * getWidth();
        grabDy = downY - dragElem.y * getHeight();
        trashTodo = todoIndex(dragElem.id);
        trashOn = trashTodo >= 0 || isBigClock(dragElem); // 할 일·원형 시계를 끌 때만 휴지통이 보인다
        trashHot = false;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (trashOn) invalidate();
    }

    /** 손가락이 휴지통 위로 들어왔는지 — 들어오고 나갈 때만 다시 그린다. */
    private void updateTrash(float x, float y) {
        if (!trashOn) return;
        boolean hot = inTrash(x, y);
        if (hot != trashHot) {
            trashHot = hot;
            invalidate();
        }
    }

    /** 휴지통의 지금 자리(px)를 {@link #trash} 에 담는다. */
    private void trashBox(int w, int h) {
        float bw = Math.min(w * TRASH_W, dp(TRASH_MAX_W_DP));
        float bh = h * TRASH_H;
        float cx = w / 2f;
        float bottom = h * TRASH_BOTTOM;
        trash[0] = cx - bw / 2f;
        trash[1] = bottom - bh;
        trash[2] = cx + bw / 2f;
        trash[3] = bottom;
    }

    /** (x, y) 가 휴지통 박스 안인가. */
    private boolean inTrash(float x, float y) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return false;
        trashBox(w, h);
        return x >= trash[0] && x <= trash[2] && y >= trash[1] && y <= trash[3];
    }

    /** 검은 바탕 + 얇은 흰 테두리 + 가운데 흰 글씨. 위에 손가락이 오면 테두리가 굵어지고 "놓으면 삭제". */
    private void drawTrash(Canvas cv, int w, int h) {
        trashBox(w, h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.BG);
        cv.drawRect(trash[0], trash[1], trash[2], trash[3], p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.FG);
        p.setStrokeWidth(Math.max(1f, dp(trashHot ? 2.5f : 1f)));
        cv.drawRect(trash[0], trash[1], trash[2], trash[3], p);
        tp.setTypeface(tf);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(Ui.FG);
        tp.setTextSize(Ui.sp(getContext(), trashHot ? 17f : 16f));
        String label = trashHot ? "놓으면 삭제" : "휴지통";
        float cy = (trash[1] + trash[3]) / 2f - (tp.ascent() + tp.descent()) / 2f;
        cv.drawText(label, (trash[0] + trash[2]) / 2f, cy, tp);
    }

    /** 끌고 있는 요소를 손가락 자리로 — 절반까지는 화면 밖으로 나가도 된다. */
    private void dragTo(float nx, float ny) {
        int w = getWidth();
        int h = getHeight();
        float ew = dragElem.w * w;
        float eh = dragElem.h * h;
        nx = clamp(nx, -ew / 2f, w - ew / 2f);
        ny = clamp(ny, -eh / 2f, h - eh / 2f);
        dragDx = nx - dragElem.x * w;
        dragDy = ny - dragElem.y * h;
        invalidate();
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /**
     * 그 자리에 있는 요소 — 위에 그려진 것부터.
     *
     * <p>두 단계로 찾는다. 먼저 글자·시계·점 메뉴 같은 것을 뒤에서부터 보고, 하나도
     * 맞지 않았을 때만 선을 뒤에서부터 본다. 선은 1dp 지만 {@link #boxOf} 가 최소
     * 36dp 높이로 잡아 주므로 꾹 누르기 쉽고, 시계·달력 같은 글자의 터치는 뺏기지 않는다.
     */
    private Elem elemAt(float x, float y) {
        int w = getWidth();
        int h = getHeight();
        for (int i = elems.size() - 1; i >= 0; i--) {
            Elem e = elems.get(i);
            if ("line".equals(e.kind)) continue; // 선은 2단계에서
            // 시계에 가려 회색으로 그린 요소는 절대 잡지 않는다 — 회색과 터치 차단이 1:1 (v1.0.6).
            if (coveredByClock(e, 0f, 0f)) continue;
            if (hitBox(e, w, h, x, y)) return e;
        }
        for (int i = elems.size() - 1; i >= 0; i--) {
            Elem e = elems.get(i);
            if (!"line".equals(e.kind)) continue;
            if (hitBox(e, w, h, x, y)) return e;
        }
        return null;
    }

    /** 손가락 (x, y) 가 이 요소의 잡는 자리 안에 있는가. */
    private boolean hitBox(Elem e, int w, int h, float x, float y) {
        if ("bigclock".equals(e.kind)) {
            // 원형 시계는 보이는 원 안쪽만 잡는다 — 사각형 모서리 여백은 그 자리 아이콘의 몫.
            return coverOf(e, w, h) && Cover.inside(circle, x, y);
        }
        boxOf(e, w, h);
        return x >= box[0] && x <= box[2] && y >= box[1] && y <= box[3];
    }

    /**
     * 원형 시계의 지금 원을 {@link #circle} 에 담는다.
     *
     * <p>끌고 있는 중이면 손가락 자리({@code dragDx}/{@code dragDy})를 더한다 — 시계를
     * 옮기는 동안에도 회색 표시가 그 원을 따라간다. 돌려주는 값은 쓸 만한 원인가.
     */
    private boolean coverOf(Elem clock, int w, int h) {
        float ox = clock == dragElem ? dragDx : 0f;
        float oy = clock == dragElem ? dragDy : 0f;
        Cover.circle(clock.x * w + ox, clock.y * h + oy, clock.w * w, clock.h * h, circle);
        return Cover.usable(circle);
    }

    /**
     * 이 요소가 지금 원형 시계에 가려 터치가 시계로 가는가 — 그리는 색과 터치 차단이 모두 이 판정을 씀다.
     *
     * <p>v1.0.6 부터는 요소의 <b>실제 보이는 글자·아이콘 영역</b>({@link #glyphRect})과 시계의
     * 원({@link Cover#circle})이 조금이라도 겹치면 가려진 것으로 본다. 칸(할 일은 화면 절반 폭)
     * 한가운데만 보던 v1.0.5 는, 시계가 칸 가운데를 덮고 글자는 왼쪽에 남아 있어도 글자를
     * 회색으로 만들었다 — 그 자리를 누르면 눌리는데도 회색이었다.
     *
     * <p>{@code elemAt()} 은 뒤에 그려진 것부터 보고(원형 시계가 맨 끝 = 맨 위), 여기서 true 인
     * 요소는 건너뛴다. 그래서 <b>회색이면 절대 안 눌리고, 시계와 겹치면 무조건 회색</b>이 된다.
     *
     * <p>선({@code line})은 1dp 라 색을 바꿔도 보이지 않고, 원형 시계 자신과 끌고 있는 요소
     * (맨 위에 그려진다)는 가려질 수 없다.
     */
    private boolean coveredByClock(Elem e, float offX, float offY) {
        Elem clock = bigClock();
        if (clock == null || clock == e) return false;
        if ("line".equals(e.kind)) return false;
        if (e == dragElem) return false; // 끌고 있는 요소는 맨 위에 그려지므로 가려지지 않는다
        if (elems.indexOf(clock) < elems.indexOf(e)) return false; // 시계보다 위에 그려진 것은 시계가 막지 않는다
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return false;
        if (!glyphRect(e, offX, offY, w, h)) return false;
        return coverOf(clock, w, h) && Cover.overlapsRect(circle, glyph[0], glyph[1], glyph[2], glyph[3]);
    }

    /**
     * 요소가 실제로 보이는 글자·아이콘의 사각형을 {@link #glyph} 에 담는다 — 잴 것이 없으면 false.
     *
     * <ul>
     *   <li>왼쪽 정렬 글자 — {@code x ~ x + min(칸 폭, 글자 폭)} (칸보다 길면 잘려 그려지므로)</li>
     *   <li>가운데 정렬 글자 — {@code cx - 글자폭/2 ~ cx + 글자폭/2}</li>
     *   <li>점 메뉴(⋮⋮⋮) — 세 점이 찍히는 3×3 영역</li>
     *   <li>세로는 글자 바닥선 {@code by} 에 폰트의 ascent·descent 를 더한 만큼</li>
     * </ul>
     *
     * <p>선과 원형 시계는 그리는 색을 바꾸지 않으므로 재지 않는다. {@code tp} 는 부르는 쪽이
     * 곧바로 다시 설정하므로 여기서 잠깐 빌려 쓴다.
     */
    private boolean glyphRect(Elem e, float offX, float offY, int w, int h) {
        if ("line".equals(e.kind) || "bigclock".equals(e.kind)) return false;
        float x = e.x * w + offX;
        float y = e.y * h + offY;
        float ew = e.w * w;
        float eh = e.h * h;
        if ("dots".equals(e.kind)) {
            float cx = x + ew / 2f;
            float cy = y + eh / 2f;
            float pitch = dp(DOTS_PITCH_DP);
            float rad = dotsRad();
            glyph[0] = cx - pitch - rad;
            glyph[1] = cy - pitch - rad;
            glyph[2] = cx + pitch + rad;
            glyph[3] = cy + pitch + rad;
            return true;
        }
        tp.setTypeface(tf);
        tp.setTextSize(e.size);
        float tw = tp.measureText(e.text);
        float base = e.by * h + offY;
        float l;
        float r;
        if (e.center) {
            float cx = x + ew / 2f;
            l = cx - tw / 2f;
            r = cx + tw / 2f;
        } else {
            l = x;
            r = x + Math.min(ew, tw);
        }
        glyph[0] = l;
        glyph[1] = base + tp.ascent();
        glyph[2] = r;
        glyph[3] = base + tp.descent();
        return r > l;
    }

    /** 점 하나의 반지름(px) — 그리기와 가려짐 판정이 같은 값을 쓴다. */
    private float dotsRad() {
        return Math.max(1.2f, dp(DOTS_RAD_DP));
    }

    private void boxOf(Elem e, int w, int h) {
        float l = e.x * w;
        float t = e.y * h;
        float r = l + e.w * w;
        float b = t + e.h * h;
        if ("clock".equals(e.id)) {
            // 작은 시계는 글자 폭만큼만 잡는다 — 옆 여백을 눌러도 시계가 켜지지 않게.
            tp.setTypeface(tf);
            tp.setTextSize(e.size);
            float tw = tp.measureText(e.text) + dp(24);
            float c = (l + r) / 2f;
            l = c - tw / 2f;
            r = c + tw / 2f;
        }
        // 원형 시계(bigclock)는 이 상자를 쓰지 않는다 — hitBox 가 원(Cover)으로 잡는다.
        float minH = dp(36);
        if (b - t < minH) {
            float c = (t + b) / 2f;
            t = c - minH / 2f;
            b = c + minH / 2f;
        }
        box[0] = l;
        box[1] = t;
        box[2] = r;
        box[3] = b;
    }

    private void tap(float x, float y) {
        Elem e = elemAt(x, y);
        if (e == null) {
            // 예전처럼 빈 곳을 누르면 할 일을 적는다.
            if (y < getHeight() * 0.63f) host.onAdd();
            return;
        }
        if ("line".equals(e.kind)) {
            // 선은 꾹 끌어서 옮길 뿐, 짧게 눌러도 하는 일이 없다(빈 곳으로도 보지 않는다).
            return;
        }
        if ("add".equals(e.id)) {
            host.onAdd();
        } else if ("clock".equals(e.id)) {
            // 시간 글자는 켜기만 한다 — 이미 켜져 있을 때 눌러도 꺼지지 않는다(v1.0.7).
            host.onShowBigClock();
        } else if ("bigclock".equals(e.id)) {
            // 원형 시계 자체를 짧게 눌러도 아무 일 없다 — 실수로 사라지지 않게(끄기는 휴지통으로).
            return;
        } else if ("cal".equals(e.id)) {
            host.onCalendar();
        } else if ("mic".equals(e.id)) {
            host.onMic();
        } else if ("done".equals(e.id)) {
            host.onDone();
        } else if ("phone".equals(e.id)) {
            host.onDialer();
        } else if ("sms".equals(e.id)) {
            host.onSms();
        } else if ("kakao".equals(e.id)) {
            host.onKakao();
        } else if ("apps".equals(e.id)) {
            host.onAllApps();
        } else {
            int i = todoIndex(e.id);
            if (i >= 0) host.onComplete(i);
        }
    }

    /** 제자리에서 꾹 — 할 일이면 고치기·지우기 창. */
    private void longTap(Elem e) {
        if (e == null) return;
        int i = todoIndex(e.id);
        if (i >= 0) host.onEdit(i);
    }

    /** 끌고 있는 요소가 원형 시계인가 — 휴지통에 놓으면 자리를 옮기지 않고 시계를 끈다(v1.0.7). */
    private static boolean isBigClock(Elem e) {
        return e != null && "bigclock".equals(e.id);
    }

    /** "t3" → 3. 할 일 요소가 아니면 -1. */
    private static int todoIndex(String id) {
        if (id == null || id.length() < 2 || id.charAt(0) != 't') return -1;
        try {
            return Integer.parseInt(id.substring(1));
        } catch (Throwable t) {
            return -1;
        }
    }
}
