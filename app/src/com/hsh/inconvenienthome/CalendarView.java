package com.hsh.inconvenienthome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

/** 흑백 글자만으로 그린 한 달 달력. 오늘과 메모가 있는 날은 엔진이 알려 준다. */
public class CalendarView extends View {

    public interface OnDay {
        void onDay(int year, int month, int day);
    }

    private static final String[] HEAD = {"일", "월", "화", "수", "목", "금", "토"};

    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final OnDay listener;

    private int year = 2026;
    private int month = 12;
    private String[] data = new String[0];
    private int today;
    private Typeface tf;
    private String fontId;

    public CalendarView(Context c, OnDay listener) {
        super(c);
        this.listener = listener;
        setBackgroundColor(Ui.BG);
        reload();
    }

    public void setMonth(int year, int month) {
        this.year = year;
        this.month = month;
        reload();
    }

    public int year() {
        return year;
    }

    public int month() {
        return month;
    }

    public void reload() {
        data = Core.calendar(year, month, System.currentTimeMillis(), Core.tzMinutes());
        today = 0;
        if (data.length > 0) {
            String[] head = data[0].split("\t", -1);
            if (head.length >= 3) {
                try {
                    today = Integer.parseInt(head[2].trim());
                } catch (Throwable ignored) {
                    today = 0;
                }
            }
        }
        invalidate();
    }

    private float dp(float v) {
        return Ui.dp(getContext(), v);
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
        float headH = dp(28);
        int weeks = Math.max(1, data.length - 1);
        float cellW = w / 7f;
        float cellH = Math.max(dp(34), (h - headH) / weeks);

        tp.setTypeface(tf);
        tp.setTextAlign(Paint.Align.CENTER);

        // 요일 머리
        tp.setTextSize(Ui.sp(getContext(), 13));
        tp.setColor(Ui.DIM);
        for (int i = 0; i < 7; i++) {
            cv.drawText(HEAD[i], cellW * (i + 0.5f), headH * 0.8f, tp);
        }

        // 날짜
        p.setColor(Ui.FG);
        p.setStrokeWidth(Math.max(1f, dp(1)));
        for (int r = 0; r < weeks; r++) {
            if (r + 1 >= data.length) break;
            String[] cells = data[r + 1].split("\t", -1);
            for (int c = 0; c < 7 && c < cells.length; c++) {
                String cell = cells[c].trim();
                if (cell.isEmpty()) continue;
                boolean memo = cell.endsWith("*");
                String digits = memo ? cell.substring(0, cell.length() - 1) : cell;
                int day;
                try {
                    day = Integer.parseInt(digits);
                } catch (Throwable t) {
                    continue;
                }
                float cx = cellW * (c + 0.5f);
                float cy = headH + cellH * (r + 0.5f);
                tp.setTextSize(Ui.sp(getContext(), 17));
                tp.setColor(day == today ? Ui.FG : Ui.MID);
                cv.drawText(String.valueOf(day), cx, cy + Ui.sp(getContext(), 6), tp);

                if (day == today) {
                    p.setColor(Ui.FG);
                    cv.drawLine(cx - cellW * 0.22f, cy + dp(12), cx + cellW * 0.22f, cy + dp(12), p);
                } else if (memo) {
                    p.setColor(Ui.DIM);
                    cv.drawLine(cx - cellW * 0.22f, cy + dp(12), cx + cellW * 0.22f, cy + dp(12), p);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        int w = getWidth();
        int h = getHeight();
        float headH = dp(28);
        int weeks = Math.max(1, data.length - 1);
        float cellW = w / 7f;
        float cellH = Math.max(dp(34), (h - headH) / weeks);

        float y = e.getY() - headH;
        if (y < 0) return true;
        int row = (int) (y / cellH);
        int col = (int) (e.getX() / cellW);
        if (row < 0 || row >= weeks || col < 0 || col >= 7) return true;
        if (row + 1 >= data.length) return true;
        String[] cells = data[row + 1].split("\t", -1);
        if (col >= cells.length) return true;
        String cell = cells[col].trim().replace("*", "");
        if (cell.isEmpty()) return true;
        try {
            int day = Integer.parseInt(cell);
            if (listener != null) listener.onDay(year, month, day);
        } catch (Throwable ignored) {
        }
        return true;
    }
}
