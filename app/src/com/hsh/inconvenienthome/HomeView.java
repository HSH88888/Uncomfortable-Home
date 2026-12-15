package com.hsh.inconvenienthome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/**
 * 홈 화면 — 손글씨 메모지 그대로.
 *
 * <pre>
 *   2열 할 일 (상단 2/3)
 *   ─────────────── 1dp
 *   화 12:00
 *   ─────────────── 1dp
 *   달력    마이크    완료
 *   ─────────────── 1dp
 *   전화   문자   카톡   ⋮⋮⋮
 * </pre>
 *
 * 아이콘도 색도 없다. 흰 글자와 1dp 선, 그리고 점 아홉 개뿐.
 * 무엇을 어느 칸에 적을지는 엔진(rust)이 정하고, 여기서는 그리기만 한다.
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
    }

    private final Host host;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final GestureDetector gd;
    private final ArrayList<RectF> cells = new ArrayList<>();

    private String[] rows = new String[0];
    private int count;
    private String clockText = "";
    private float scroll;
    private float maxScroll;
    private Typeface tf;
    private boolean serif;

    private final RectF rCal = new RectF(), rMic = new RectF(), rDone = new RectF();
    private final RectF rPhone = new RectF(), rSms = new RectF(), rKakao = new RectF(), rApps = new RectF();

    public HomeView(Context c, Host host) {
        super(c);
        this.host = host;
        setBackgroundColor(Ui.BG);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                HomeView.this.tap(e.getX(), e.getY());
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                HomeView.this.longPress(e.getX(), e.getY());
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (maxScroll <= 0) return false;
                scroll = clamp(scroll + dy, 0, maxScroll);
                invalidate();
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (maxScroll <= 0) return false;
                scroll = clamp(scroll - vy * 0.10f, 0, maxScroll);
                invalidate();
                return true;
            }
        });
        refresh();
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private float dp(float v) {
        return Ui.dp(getContext(), v);
    }

    private float spVal(float v) {
        return Ui.sp(getContext(), v);
    }

    /** 엔진에서 지금의 할 일·시계를 다시 받아 온다. */
    public void refresh() {
        rows = Core.homeRows();
        count = Core.todoLines().length;
        clockText = Core.clock(System.currentTimeMillis(), Core.tzMinutes());
        invalidate();
    }

    public void tick() {
        String now = Core.clock(System.currentTimeMillis(), Core.tzMinutes());
        if (!now.equals(clockText)) {
            clockText = now;
            invalidate();
        }
    }

    private void syncFont() {
        boolean s = Ui.serif(getContext());
        if (tf == null || s != serif) {
            serif = s;
            tf = Ui.tf(getContext());
            tp.setTypeface(tf);
            p.setTypeface(tf);
        }
    }

    @Override
    protected void onDraw(Canvas cv) {
        syncFont();
        int w = getWidth();
        int h = getHeight();
        float pad = dp(18);
        float gap = dp(22);
        float line = Math.max(1f, dp(1));

        float topH = h * 0.63f;
        float clockH = dp(76);
        float barH = dp(64);
        float y1 = topH;
        float y2 = y1 + clockH;
        float y3 = y2 + barH;

        tp.setTypeface(tf);
        tp.setColor(Ui.FG);
        tp.setTextAlign(Paint.Align.LEFT);

        // ── 상단 2/3: 2열 할 일 ─────────────────────────
        cells.clear();
        float colW = (w - pad * 2 - gap) / 2f;
        float rowH = dp(46);
        float contentTop = dp(14);
        int rowCount = rows.length;
        int totalCells = rowCount * 2 + 1;

        float need = ((totalCells + 1) / 2) * rowH + dp(10);
        maxScroll = Math.max(0, need - (topH - contentTop));
        scroll = clamp(scroll, 0, maxScroll);

        cv.save();
        cv.clipRect(0, 0, w, topH);

        for (int i = 0; i < totalCells; i++) {
            int row = i / 2;
            int col = i % 2;
            float x = pad + col * (colW + gap);
            float top = contentTop + row * rowH - scroll;
            float baseline = top + rowH * 0.66f;
            RectF r = new RectF(x, top, x + colW, top + rowH);
            cells.add(r);

            String text;
            int color;
            if (i < rowCount * 2) {
                String[] parts = rows[row].split("\t", -1);
                text = col == 0 ? parts[0] : (parts.length > 1 ? parts[1] : "");
                if (text.isEmpty()) {
                    continue;
                }
                color = Ui.FG;
            } else {
                text = count == 0 ? "할 일을 적어 두세요" : "추가";
                color = Ui.DIM;
            }
            if (top > topH || top + rowH < 0) continue;
            tp.setTextSize(spVal(21));
            tp.setColor(color);
            CharSequence cut = TextUtils.ellipsize(text, tp, colW - dp(2), TextUtils.TruncateAt.END);
            cv.drawText(cut, 0, cut.length(), x, baseline, tp);
        }
        cv.restore();

        // ── 선과 시계 ────────────────────────────────────
        p.setColor(Ui.FG);
        p.setStrokeWidth(line);
        cv.drawLine(pad, y1, w - pad, y1, p);

        tp.setTextSize(spVal(30));
        tp.setColor(Ui.FG);
        tp.setTextAlign(Paint.Align.CENTER);
        cv.drawText(clockText, w / 2f, y1 + clockH * 0.70f, tp);
        tp.setTextAlign(Paint.Align.LEFT);

        p.setColor(Ui.FG);
        cv.drawLine(pad, y2, w - pad, y2, p);

        // ── 달력 · 마이크 · 완료 ─────────────────────────
        float third = w / 3f;
        tp.setTextSize(spVal(20));
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(Ui.FG);
        float by = y2 + barH * 0.68f;
        cv.drawText("달력", third * 0.5f, by, tp);
        cv.drawText("마이크", third * 1.5f, by, tp);
        cv.drawText("완료", third * 2.5f, by, tp);
        rCal.set(0, y2, third, y3);
        rMic.set(third, y2, third * 2, y3);
        rDone.set(third * 2, y2, w, y3);

        p.setColor(Ui.FG);
        cv.drawLine(pad, y3, w - pad, y3, p);

        // ── 전화 · 문자 · 카톡 · ⋮⋮⋮ ────────────────────
        float q = w / 4f;
        float botY = y3 + (h - y3) * 0.60f;
        tp.setTextSize(spVal(19));
        cv.drawText("전화", q * 0.5f, botY, tp);
        cv.drawText("문자", q * 1.5f, botY, tp);
        cv.drawText("카톡", q * 2.5f, botY, tp);
        rPhone.set(0, y3, q, h);
        rSms.set(q, y3, q * 2, h);
        rKakao.set(q, y3, q * 3, h);
        rApps.set(q * 3, y3, w, h);

        p.setColor(Ui.FG);
        p.setStyle(Paint.Style.FILL);
        float cx = q * 3.5f;
        float cy = (y3 + h) / 2f;
        float pitch = dp(6.2f);
        float rad = Math.max(1.2f, dp(1.6f));
        for (int gy = -1; gy <= 1; gy++) {
            for (int gx = -1; gx <= 1; gx++) {
                cv.drawCircle(cx + gx * pitch, cy + gy * pitch, rad, p);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        gd.onTouchEvent(e);
        return true;
    }

    private void tap(float x, float y) {
        int w = getWidth();
        int h = getHeight();
        float topH = h * 0.63f;
        float barTop = topH + dp(76);
        float botTop = barTop + dp(64);

        if (y < topH) {
            for (int i = 0; i < cells.size(); i++) {
                if (cells.get(i).contains(x, y)) {
                    if (i < count) host.onComplete(i);
                    else if (i == count || i == cells.size() - 1) host.onAdd();
                    return;
                }
            }
            host.onAdd();
            return;
        }
        if (y < barTop) return;
        if (y < botTop) {
            float third = w / 3f;
            if (x < third) host.onCalendar();
            else if (x < third * 2) host.onMic();
            else host.onDone();
            return;
        }
        float q = w / 4f;
        if (x < q) host.onDialer();
        else if (x < q * 2) host.onSms();
        else if (x < q * 3) host.onKakao();
        else host.onAllApps();
    }

    private void longPress(float x, float y) {
        if (y >= getHeight() * 0.63f) return;
        for (int i = 0; i < cells.size() && i < count; i++) {
            if (cells.get(i).contains(x, y)) {
                host.onEdit(i);
                return;
            }
        }
    }
}
