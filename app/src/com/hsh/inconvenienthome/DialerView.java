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
 * 글자만 있는 전화기.
 *
 * <pre>
 *   1  2  3
 *   4  5  6
 *   7  8  9
 *   *  0  #  지움
 *   ───────────────
 *   010-1234-5678
 *   ───────────────
 *   최근   연락처   뒤로
 *   ───────────────
 *        전화
 * </pre>
 *
 * 번호를 나누고 다이얼에 담는 일은 엔진이 한다.
 */
public class DialerView extends View {

    public interface Host {
        void call(String number);

        void sms(String number);

        void back();

        String[] recents();

        String[] contacts();
    }

    private static final int MODE_KEYPAD = 0;
    private static final int MODE_RECENTS = 1;
    private static final int MODE_CONTACTS = 2;

    private final Host host;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final GestureDetector gd;
    private final ArrayList<RectF> keys = new ArrayList<>();
    private final String[] keyLabels = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#", "지움"};
    private final RectF rRecents = new RectF(), rContacts = new RectF(), rBack = new RectF(),
            rCall = new RectF(), rClear = new RectF();

    private int mode = MODE_KEYPAD;
    private String number = "";
    private String[] list = new String[0];
    private float listScroll;
    private float maxScroll;
    private Typeface tf;
    private String fontId;

    public DialerView(Context c, Host host) {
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
                tap(e.getX(), e.getY());
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                longTap(e.getX(), e.getY());
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (mode == MODE_KEYPAD || maxScroll <= 0) return false;
                listScroll = clamp(listScroll + dy, 0, maxScroll);
                invalidate();
                return true;
            }
        });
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

    public void refreshNumber() {
        number = Core.dialText();
        if (Core.isError(number)) number = "";
        invalidate();
    }

    public void setMode(int m) {
        mode = m;
        listScroll = 0;
        if (m == MODE_RECENTS) list = host.recents();
        else if (m == MODE_CONTACTS) list = host.contacts();
        invalidate();
    }

    public int mode() {
        return mode;
    }

    private void tap(float x, float y) {
        int w = getWidth();
        int h = getHeight();
        float topH = h * 0.63f;

        if (y < topH) {
            if (mode == MODE_KEYPAD) {
                for (int i = 0; i < keys.size() && i < keyLabels.length; i++) {
                    if (keys.get(i).contains(x, y)) {
                        String key = keyLabels[i];
                        if ("지움".equals(key)) {
                            number = Core.dialBack();
                        } else {
                            number = Core.dialKey(key);
                        }
                        if (Core.isError(number)) number = "";
                        invalidate();
                        return;
                    }
                }
            } else {
                int row = (int) ((y + listScroll - dp(8)) / dp(46));
                if (row >= 0 && row < list.length) {
                    String[] parts = list[row].split("\t", -1);
                    String num = parts.length > 3 ? parts[3] : "";
                    if (!num.isEmpty()) host.call(num);
                }
                return;
            }
            return;
        }

        if (rRecents.contains(x, y)) {
            setMode(mode == MODE_RECENTS ? MODE_KEYPAD : MODE_RECENTS);
            return;
        }
        if (rContacts.contains(x, y)) {
            setMode(mode == MODE_CONTACTS ? MODE_KEYPAD : MODE_CONTACTS);
            return;
        }
        if (rBack.contains(x, y)) {
            if (mode != MODE_KEYPAD) setMode(MODE_KEYPAD);
            else host.back();
            return;
        }
        if (rCall.contains(x, y)) {
            String raw = Core.dialRaw();
            if (Core.isError(raw)) raw = "";
            if (!raw.isEmpty()) host.call(raw);
            else Dlg.toast((android.app.Activity) getContext(), "번호를 입력하세요");
        }
    }

    private void longTap(float x, float y) {
        int h = getHeight();
        if (y < h * 0.63f && mode == MODE_KEYPAD) {
            for (int i = 0; i < keys.size() && i < keyLabels.length; i++) {
                if (keys.get(i).contains(x, y) && "지움".equals(keyLabels[i])) {
                    number = Core.dialClear();
                    if (Core.isError(number)) number = "";
                    invalidate();
                    return;
                }
            }
            return;
        }
        if (mode != MODE_KEYPAD && y < h * 0.63f) {
            int row = (int) ((y + listScroll - dp(8)) / dp(46));
            if (row >= 0 && row < list.length) {
                String[] parts = list[row].split("\t", -1);
                String num = parts.length > 3 ? parts[3] : "";
                if (!num.isEmpty()) host.sms(num);
            }
        }
    }

    @Override
    protected void onDraw(Canvas cv) {
        String s = Ui.fontId(getContext());
        if (tf == null || !s.equals(fontId)) {
            fontId = s;
            tf = Ui.tf(getContext());
            tp.setTypeface(tf);
            p.setTypeface(tf);
        }
        int w = getWidth();
        int h = getHeight();
        float pad = dp(16);
        float line = Math.max(1f, dp(1));
        float topH = h * 0.63f;
        float numH = dp(54);
        float barH = dp(56);

        tp.setTypeface(tf);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(Ui.FG);

        // ── 위 2/3 ───────────────────────────────────────
        cv.save();
        cv.clipRect(0, 0, w, topH);
        if (mode == MODE_KEYPAD) {
            keys.clear();
            float bigRowH = (topH - dp(8) - dp(56)) / 3f;
            float cellW = w / 3f;
            for (int i = 0; i < 9; i++) {
                int r = i / 3;
                int c = i % 3;
                RectF cell = new RectF(c * cellW, dp(4) + r * bigRowH, (c + 1) * cellW,
                        dp(4) + (r + 1) * bigRowH);
                keys.add(cell);
                tp.setTextSize(spVal(34));
                tp.setColor(Ui.FG);
                cv.drawText(keyLabels[i], cell.centerX(), cell.centerY() + spVal(12), tp);
            }
            // * 0 # 지움 (작게)
            float smallTop = dp(4) + 3 * bigRowH;
            float smallH = dp(56);
            float smallW = w / 4f;
            for (int i = 0; i < 4; i++) {
                String label = keyLabels[9 + i];
                RectF cell = new RectF(i * smallW, smallTop, (i + 1) * smallW, smallTop + smallH);
                keys.add(cell);
                tp.setTextSize(spVal("지움".equals(label) ? 16 : 19));
                tp.setColor("지움".equals(label) ? Ui.MID : Ui.FG);
                cv.drawText(label, cell.centerX(), cell.centerY() + spVal(7), tp);
            }
        } else {
            float rowH = dp(46);
            float per = (list.length + 1) * rowH + dp(8);
            maxScroll = Math.max(0, per - topH);
            listScroll = clamp(listScroll, 0, maxScroll);
            if (list.length == 0) {
                tp.setTextSize(spVal(15));
                tp.setColor(Ui.DIM);
                tp.setTextAlign(Paint.Align.LEFT);
                cv.drawText(mode == MODE_RECENTS ? "최근 통화가 없습니다" : "연락처가 없습니다",
                        pad, dp(40), tp);
                tp.setTextAlign(Paint.Align.CENTER);
            }
            for (int i = 0; i < list.length; i++) {
                String[] parts = list[i].split("\t", -1);
                if (parts.length < 2) continue;
                float top = dp(8) + i * rowH - listScroll;
                if (top > topH || top + rowH < 0) continue;
                String dir = parts[0];
                String label = parts[1];
                String when = parts.length > 2 ? parts[2] : "";

                tp.setTextAlign(Paint.Align.LEFT);
                tp.setTextSize(spVal(13));
                tp.setColor(Ui.DIM);
                cv.drawText(dir, pad, top + rowH * 0.62f, tp);

                tp.setTextSize(spVal(18));
                tp.setColor(Ui.FG);
                float x = pad + dp(44);
                CharSequence cut = TextUtils.ellipsize(label, tp, w - x - dp(80),
                        TextUtils.TruncateAt.END);
                cv.drawText(cut, 0, cut.length(), x, top + rowH * 0.62f, tp);

                tp.setTextAlign(Paint.Align.RIGHT);
                tp.setTextSize(spVal(13));
                tp.setColor(Ui.DIM);
                cv.drawText(when, w - pad, top + rowH * 0.62f, tp);

                p.setColor(0xFF222222);
                cv.drawLine(pad, top + rowH, w - pad, top + rowH, p);
            }
            tp.setTextAlign(Paint.Align.CENTER);
        }
        cv.restore();

        // ── 선과 번호 ────────────────────────────────────
        p.setColor(Ui.FG);
        p.setStrokeWidth(line);
        cv.drawLine(pad, topH, w - pad, topH, p);

        tp.setTextSize(spVal(23));
        tp.setColor(number.isEmpty() ? Ui.DIM : Ui.FG);
        String shown = number.isEmpty() ? "번호를 입력하세요" : number;
        tp.setTextAlign(Paint.Align.CENTER);
        CharSequence cut = TextUtils.ellipsize(shown, tp, w - pad * 2, TextUtils.TruncateAt.START);
        cv.drawText(cut, 0, cut.length(), w / 2f, topH + numH * 0.66f, tp);

        float y2 = topH + numH;
        p.setColor(Ui.FG);
        cv.drawLine(pad, y2, w - pad, y2, p);

        // ── 최근 · 연락처 · 뒤로 ─────────────────────────
        float y3 = y2 + barH;
        float third = w / 3f;
        tp.setTextSize(spVal(17));
        tp.setColor(Ui.FG);
        String first = mode == MODE_KEYPAD ? "최근" : "키패드";
        String second = mode == MODE_CONTACTS ? "최근" : "연락처";
        cv.drawText(first, third * 0.5f, y2 + barH * 0.66f, tp);
        cv.drawText(second, third * 1.5f, y2 + barH * 0.66f, tp);
        cv.drawText("뒤로", third * 2.5f, y2 + barH * 0.66f, tp);
        rRecents.set(0, y2, third, y3);
        rContacts.set(third, y2, third * 2, y3);
        rBack.set(third * 2, y2, w, y3);

        p.setColor(Ui.FG);
        cv.drawLine(pad, y3, w - pad, y3, p);

        // ── 전화 ─────────────────────────────────────────
        rCall.set(0, y3, w, h);
        tp.setTextSize(spVal(26));
        tp.setColor(Ui.FG);
        cv.drawText("전화", w / 2f, y3 + (h - y3) * 0.62f, tp);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        gd.onTouchEvent(e);
        return true;
    }
}
